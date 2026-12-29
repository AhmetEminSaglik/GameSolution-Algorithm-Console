package batch;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import game.play.checkpoint.SolverState;
import persistence.DbConfig;
import persistence.MachineInfo;
import persistence.RunMapTypeIds;
import print.NumberText;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Sirali kosunun tablolari (docker/initdb/14_batch_run.sql). SQL hatalari {@link IllegalStateException} olur. */
final class BatchStore implements AutoCloseable {

    private static final String SQUARE = "grid_map_id = ? AND algorithm_id = ? AND start_x = ? AND start_y = ?";

    /** Burada kurulur, cunku initdb dosyalari kurulu bir DB'de calismaz. Site de okur. */
    private static final String PLAN_TABLES = """
            CREATE TABLE IF NOT EXISTS batch_plan (              -- kosu sirasi, her acilista bastan yazilir
                position     integer  PRIMARY KEY,
                grid_map_id  smallint NOT NULL REFERENCES grid_map(id),
                algorithm_id smallint NOT NULL REFERENCES solving_algorithm(id),
                limit_ms     bigint                              -- NULL = bitene kadar
            );
            CREATE TABLE IF NOT EXISTS batch_pause (             -- suresi dolup birakilan tahtalar
                grid_map_id  smallint NOT NULL REFERENCES grid_map(id),
                algorithm_id smallint NOT NULL REFERENCES solving_algorithm(id),
                paused_at    timestamptz NOT NULL DEFAULT now(),
                limit_ms     bigint   NOT NULL,
                resumed_at   timestamptz,                        -- sinir yukseltilip devam edildiyse
                PRIMARY KEY (grid_map_id, algorithm_id, paused_at)
            );
            """;

    private interface Work<T> {
        T run(Connection c) throws SQLException;
    }

    private final HikariDataSource dataSource;
    private final Map<Integer, Integer> gridMapIds = new HashMap<>();
    private final Map<BatchAlgorithm, Integer> algorithmIds = new HashMap<>();
    private final Integer machineId;

    BatchStore(DbConfig cfg) {
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(cfg.url());
        hc.setUsername(cfg.user());
        hc.setPassword(cfg.password());
        hc.setMaximumPoolSize(1);
        hc.setPoolName("batch");
        dataSource = new HikariDataSource(hc);
        try {
            inTransaction(c -> {
                try (PreparedStatement ps = c.prepareStatement("SELECT to_regclass('batch_square') IS NOT NULL");
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (!rs.getBoolean(1)) {
                        throw new IllegalStateException("batch tablolari yok, once docker/initdb/14_batch_run.sql calistirilmali");
                    }
                }
                try (Statement st = c.createStatement()) {
                    st.execute(PLAN_TABLES);
                }
                return null;
            });
            machineId = inTransaction(MachineInfo::resolve);
        } catch (RuntimeException e) {
            dataSource.close();
            throw e;
        }
    }

    SquareKey key(BatchJob job, BatchJob.StartSquare square) {
        return new SquareKey(gridMapId(job.size()), algorithmId(job.algorithm()), square.x(), square.y());
    }

    boolean hasResult(BatchJob job) {
        int map = gridMapId(job.size());          // havuzda tek baglanti var: aramalar transaction disinda
        int algorithm = algorithmId(job.algorithm());
        return inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT 1 FROM batch_result WHERE grid_map_id = ? AND algorithm_id = ? AND run_map_type_id = ?
                    """)) {
                ps.setInt(1, map);
                ps.setInt(2, algorithm);
                ps.setInt(3, job.runMapType().id());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    void savePlan(List<BatchJob> jobs) {
        record Board(int gridMapId, int algorithmId) {
        }
        Map<Board, Long> plan = new LinkedHashMap<>();
        for (BatchJob job : jobs) {
            plan.putIfAbsent(new Board(gridMapId(job.size()), algorithmId(job.algorithm())), job.limitMs());
        }
        inTransaction(c -> {
            try (Statement st = c.createStatement();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO batch_plan VALUES (?,?,?,?)")) {
                st.execute("DELETE FROM batch_plan");
                int position = 0;
                for (Map.Entry<Board, Long> step : plan.entrySet()) {
                    ps.setInt(1, ++position);
                    ps.setInt(2, step.getKey().gridMapId());
                    ps.setInt(3, step.getKey().algorithmId());
                    ps.setObject(4, step.getValue() == BatchJob.NO_LIMIT ? null : step.getValue(), Types.BIGINT);
                    ps.executeUpdate();
                }
            }
            return null;
        });
    }

    /** Suresi dolan tahta; zaten birakilmissa ikinci satir eklenmez. */
    void pause(BatchJob job) {
        updateBoard(job, """
                INSERT INTO batch_pause (limit_ms, grid_map_id, algorithm_id)
                SELECT ?, b.g, b.a FROM (SELECT ?::smallint AS g, ?::smallint AS a) b
                 WHERE NOT EXISTS (SELECT 1 FROM batch_pause p
                                    WHERE p.grid_map_id = b.g AND p.algorithm_id = b.a AND p.resumed_at IS NULL)
                """, job.limitMs());
    }

    void unpause(BatchJob job) {
        updateBoard(job, """
                UPDATE batch_pause SET resumed_at = now()
                 WHERE resumed_at IS NULL AND grid_map_id = ? AND algorithm_id = ?
                """);
    }

    private void updateBoard(BatchJob job, String sql, long... before) {
        int map = gridMapId(job.size());
        int algorithm = algorithmId(job.algorithm());
        inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                int i = 0;
                for (long value : before) {
                    ps.setLong(++i, value);
                }
                ps.setInt(++i, map);
                ps.setInt(++i, algorithm);
                ps.executeUpdate();
            }
            return null;
        });
    }

    /** Algoritmanin bu tahtada simdiye kadarki saf cozme suresi. */
    long solveMs(BatchJob job) {
        return progress(job)[0];
    }

    String progressText(BatchJob job) {
        long[] p = progress(job);
        return "cozum=" + NumberText.of(p[1]) + " adim=" + NumberText.of(p[2]) + " dummy=" + NumberText.of(p[3]);
    }

    private long[] progress(BatchJob job) {
        int map = gridMapId(job.size());
        int algorithm = algorithmId(job.algorithm());
        return inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT coalesce(sum(solve_ms), 0), coalesce(sum(solutions), 0), coalesce(sum(steps), 0),
                           coalesce(sum(dummy_back_steps), 0)
                      FROM batch_square WHERE grid_map_id = ? AND algorithm_id = ?
                    """)) {
                ps.setInt(1, map);
                ps.setInt(2, algorithm);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return new long[]{rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4)};
                }
            }
        });
    }

    boolean isCompleted(SquareKey key) {
        return inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM batch_square WHERE status = 'COMPLETED' AND " + SQUARE)) {
                bind(ps, key);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    /** Bitmemis kareyi acar ve son checkpoint'ini verir. */
    StoredCheckpoint openSquare(SquareKey key) {
        return inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO batch_square (grid_map_id, algorithm_id, start_x, start_y, status, machine_id)
                    VALUES (?,?,?,?,'RUNNING',?) ON CONFLICT DO NOTHING
                    """)) {
                bind(ps, key);
                ps.setObject(5, machineId, Types.SMALLINT);
                if (ps.executeUpdate() == 1) {
                    return StoredCheckpoint.START;
                }
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE batch_square SET restart_count = restart_count + 1"
                    + " WHERE status <> 'COMPLETED' AND " + SQUARE)) {
                bind(ps, key);
                ps.executeUpdate();
            }
            return lastCheckpoint(c, key);
        });
    }

    private static StoredCheckpoint lastCheckpoint(Connection c, SquareKey key) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT path, visited_dirs, exit_located, one_way_list, locked_back_lose,
                       solutions, steps, back_steps, dummy_back_steps, solve_ms, save_ms
                  FROM batch_checkpoint WHERE\s""" + SQUARE + " ORDER BY steps DESC LIMIT 1")) {
            bind(ps, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return StoredCheckpoint.START;
                }
                byte[] visited = rs.getBytes(2);
                SolverState.GameMemory memory = visited == null ? null
                        : new SolverState.GameMemory(visited, rs.getBoolean(3), rs.getBytes(4), rs.getBoolean(5));
                return new StoredCheckpoint(new SolverState(rs.getBytes(1), memory, rs.getLong(6), rs.getLong(7),
                        rs.getLong(8), rs.getLong(9)), rs.getLong(10), rs.getLong(11));
            }
        }
    }

    /** Hepsi ya da hicbiri yazilir; tekrar denenince ayni satir ikinci kez eklenmez. */
    void saveCheckpoints(SquareKey key, List<StoredCheckpoint> checkpoints) {
        if (checkpoints.isEmpty()) {
            return;
        }
        inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO batch_checkpoint (grid_map_id, algorithm_id, start_x, start_y,
                           steps, solutions, back_steps, dummy_back_steps, solve_ms, save_ms,
                           path, visited_dirs, exit_located, one_way_list, locked_back_lose)
                    VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT DO NOTHING
                    """)) {
                for (StoredCheckpoint checkpoint : checkpoints) {
                    SolverState s = checkpoint.state();
                    SolverState.GameMemory m = s.memory();
                    bind(ps, key);
                    ps.setLong(5, s.steps());
                    ps.setLong(6, s.solutions());
                    ps.setLong(7, s.backSteps());
                    ps.setLong(8, s.dummyBackSteps());
                    ps.setLong(9, checkpoint.solveMs());
                    ps.setLong(10, checkpoint.saveMs());
                    ps.setBytes(11, s.path());
                    ps.setBytes(12, m == null ? null : m.visitedDirections());
                    ps.setObject(13, m == null ? null : m.exitLocated(), Types.BOOLEAN);
                    ps.setBytes(14, m == null ? null : m.oneWayList());
                    ps.setObject(15, m == null ? null : m.lockedBackLose(), Types.BOOLEAN);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            updateSquare(c, key, checkpoints.get(checkpoints.size() - 1), false);
            return null;
        });
    }

    void completeSquare(SquareKey key, StoredCheckpoint end) {
        inTransaction(c -> {
            updateSquare(c, key, end, true);
            return null;
        });
    }

    private void updateSquare(Connection c, SquareKey key, StoredCheckpoint last, boolean completed) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                UPDATE batch_square q SET solutions = ?, steps = ?, back_steps = ?, dummy_back_steps = ?,
                       solve_ms = ?, save_ms = ?, machine_id = ?, status = ?,
                       finished_at = CASE WHEN ? THEN now() END,
                       checkpoint_rows = (SELECT count(*) FROM batch_checkpoint k
                                           WHERE (k.grid_map_id, k.algorithm_id, k.start_x, k.start_y)
                                               = (q.grid_map_id, q.algorithm_id, q.start_x, q.start_y))
                 WHERE\s""" + SQUARE)) {
            ps.setLong(1, last.state().solutions());
            ps.setLong(2, last.state().steps());
            ps.setLong(3, last.state().backSteps());
            ps.setLong(4, last.state().dummyBackSteps());
            ps.setLong(5, last.solveMs());
            ps.setLong(6, last.saveMs());
            ps.setObject(7, machineId, Types.SMALLINT);
            ps.setString(8, completed ? "COMPLETED" : "RUNNING");
            ps.setBoolean(9, completed);
            bind(ps, key, 10);
            ps.executeUpdate();
        }
    }

    /** Isin butun kareleri bitti: toplamlari {@code batch_result}'a yazar. */
    BatchResult saveResult(BatchJob job) {
        int map = gridMapId(job.size());
        int algorithm = algorithmId(job.algorithm());
        inTransaction(c -> {
            int type = RunMapTypeIds.resolve(c, job.runMapType());
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT start_x, start_y, solutions, steps, back_steps, dummy_back_steps, solve_ms, save_ms,
                           checkpoint_rows, restart_count, machine_id, started_at, finished_at
                      FROM batch_square WHERE grid_map_id = ? AND algorithm_id = ? AND status = 'COMPLETED'
                    """)) {
                ps.setInt(1, map);
                ps.setInt(2, algorithm);
                long[] sum = new long[9];
                int squares = 0;
                Integer machine = null;
                boolean sameMachine = true;
                OffsetDateTime started = null;
                OffsetDateTime finished = null;
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int multiplier = job.runMapType().multiplier(job.size(), rs.getInt(1), rs.getInt(2));
                        if (multiplier == 0) {
                            continue;
                        }
                        for (int i = 0; i < 8; i++) {
                            sum[i] += rs.getLong(3 + i);
                        }
                        sum[8] += rs.getLong(3) * multiplier;
                        Integer m = rs.getObject(11, Integer.class);
                        sameMachine &= squares == 0 || Objects.equals(machine, m);
                        machine = m;
                        OffsetDateTime start = rs.getObject(12, OffsetDateTime.class);
                        OffsetDateTime end = rs.getObject(13, OffsetDateTime.class);
                        started = started == null || start.isBefore(started) ? start : started;
                        finished = finished == null || end.isAfter(finished) ? end : finished;
                        squares++;
                    }
                }
                if (squares != job.squares().size()) {
                    throw new IllegalStateException(job + ": " + job.squares().size() + " kareden " + squares + " tanesi bitmis");
                }
                try (PreparedStatement insert = c.prepareStatement("""
                        INSERT INTO batch_result (grid_map_id, algorithm_id, run_map_type_id, square_count,
                               visited_solutions, total_solutions, steps, back_steps, dummy_back_steps,
                               solve_ms, solve_text, save_ms, checkpoint_rows, restart_count,
                               machine_id, started_at, finished_at)
                        VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT DO NOTHING
                        """)) {
                    insert.setInt(1, map);
                    insert.setInt(2, algorithm);
                    insert.setInt(3, type);
                    insert.setInt(4, squares);
                    insert.setLong(5, sum[0]);
                    insert.setLong(6, sum[8]);
                    insert.setLong(7, sum[1] + squares - 1);     // kareden kareye gecis de 1 adim (bkz. PlayGame)
                    insert.setLong(8, sum[2]);
                    insert.setLong(9, sum[3]);
                    insert.setLong(10, sum[4]);
                    insert.setString(11, BatchResult.durationText(sum[4]));
                    insert.setLong(12, sum[5]);
                    insert.setLong(13, sum[6]);
                    insert.setLong(14, sum[7]);
                    insert.setObject(15, sameMachine ? machine : null, Types.SMALLINT);
                    insert.setObject(16, started);
                    insert.setObject(17, finished);
                    insert.executeUpdate();
                }
            }
            return null;
        });
        return results().stream().filter(r -> r.size() == job.size() && r.algorithm().equals(job.algorithm().key())
                && r.runMapType().equals(job.runMapType().name())).findFirst().orElseThrow();
    }

    /** Biten isler, en yenisi basta. */
    List<BatchResult> results() {
        return inTransaction(c -> {
            Map<String, String> keys = new HashMap<>();
            for (BatchAlgorithm algorithm : BatchAlgorithm.values()) {
                keys.put(algorithm.code(), algorithm.key());
            }
            List<BatchResult> results = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT a.code, g.row_size, t.code, r.square_count, r.visited_solutions, r.total_solutions, r.steps,
                           r.back_steps, r.dummy_back_steps, r.solve_ms, r.solve_text, r.save_ms, r.checkpoint_rows,
                           r.restart_count, coalesce(m.cpu_model, m.hostname, ''), r.started_at, r.finished_at
                      FROM batch_result r
                      JOIN solving_algorithm a ON a.id = r.algorithm_id
                      JOIN grid_map g ON g.id = r.grid_map_id
                      JOIN run_map_type t ON t.id = r.run_map_type_id
                      LEFT JOIN machine m ON m.id = r.machine_id
                     ORDER BY r.finished_at DESC, r.run_map_type_id, a.id DESC
                    """);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new BatchResult(keys.getOrDefault(rs.getString(1), rs.getString(1)), rs.getInt(2),
                            rs.getString(3), rs.getInt(4), rs.getLong(5), rs.getLong(6), rs.getLong(7), rs.getLong(8),
                            rs.getLong(9), rs.getLong(10), rs.getString(11), rs.getLong(12), rs.getLong(13),
                            rs.getInt(14), rs.getString(15), rs.getObject(16, OffsetDateTime.class),
                            rs.getObject(17, OffsetDateTime.class)));
                }
            }
            return results;
        });
    }

    private int gridMapId(int size) {
        return gridMapIds.computeIfAbsent(size, s -> lookUp("SELECT id FROM grid_map WHERE row_size = ? AND col_size = ?", s, s));
    }

    private int algorithmId(BatchAlgorithm algorithm) {
        return algorithmIds.computeIfAbsent(algorithm, a -> {
            registerIfMissing(a);
            return lookUp("SELECT id FROM solving_algorithm WHERE code = ?", a.code());
        });
    }

    /** initdb dosyalari sadece ilk kurulumda calisir; sonradan eklenen algoritmanin satirini kosu kendisi acar. */
    private void registerIfMissing(BatchAlgorithm algorithm) {
        inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO solving_algorithm (id, code, name, description)
                    SELECT COALESCE(MAX(id), 0) + 1, ?, ?, ? FROM solving_algorithm
                    HAVING NOT EXISTS (SELECT 1 FROM solving_algorithm WHERE code = ?)
                    """)) {
                ps.setString(1, algorithm.code());
                ps.setString(2, algorithm.key() + ": " + algorithm.code());
                ps.setString(3, "Sirali kosu ekledi.");
                ps.setString(4, algorithm.code());
                ps.executeUpdate();
            }
            return null;
        });
    }

    private int lookUp(String sql, Object... args) {
        return inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < args.length; i++) {
                    ps.setObject(i + 1, args[i]);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException("DB'de kayit yok: " + sql + " " + List.of(args));
                    }
                    return rs.getInt(1);
                }
            }
        });
    }

    private static void bind(PreparedStatement ps, SquareKey key) throws SQLException {
        bind(ps, key, 1);
    }

    private static void bind(PreparedStatement ps, SquareKey key, int first) throws SQLException {
        ps.setInt(first, key.gridMapId());
        ps.setInt(first + 1, key.algorithmId());
        ps.setInt(first + 2, key.x());
        ps.setInt(first + 3, key.y());
    }

    private <T> T inTransaction(Work<T> work) {
        try (Connection c = dataSource.getConnection()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        dataSource.close();
    }
}
