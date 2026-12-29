-- Sirali kosu (java -jar ... --batch): kare kare ilerleme, checkpoint ve kalici sonuc.
-- Var olan tablolara dokunmaz, sadece yeni tablo ve algoritma satiri ekler; tekrar calistirilabilir.
--   docker exec -i dev-postgres psql -U pathexplorer -d pathexplorer < docker/initdb/14_batch_run.sql
BEGIN;

INSERT INTO solving_algorithm (id, code, name, description) VALUES
 (4, 'FastSecondSolver', '2h: hizli 2. algoritma',
  '2. algoritmanin cikmaz sokak kurali; tahta tek bir long (bitboard), hamlede nesne uretilmez.'),
 (5, 'ThirdSolver', '3: komsu sayisi',
  'Her bos karenin bos komsu sayisi izlenir. Tek komsulu kare bitis adayidir; en fazla 2 tane olabilir, '
  'bunlarin da en fazla 1''i su anki kareye komsu olmayabilir.'),
 (6, 'ThirdSolver_GroupRules', '3m: komsu sayisi + grup ve mavi kare',
  '3''un kurallari ve her adimda grup / mavi kare kontrolu.')
ON CONFLICT DO NOTHING;

-- Bir algoritmanin bir tahtadaki tek baslangic karesi. UNIQUE ve ALL ayni satirlari kullanir:
-- UNIQUE'te biten kare ALL'da yeniden cozulmez.
CREATE TABLE IF NOT EXISTS batch_square (
    grid_map_id      smallint NOT NULL REFERENCES grid_map(id),
    algorithm_id     smallint NOT NULL REFERENCES solving_algorithm(id),
    start_x          smallint NOT NULL,
    start_y          smallint NOT NULL,
    status           varchar(10) NOT NULL,              -- RUNNING | COMPLETED
    solutions        bigint   NOT NULL DEFAULT 0,
    steps            bigint   NOT NULL DEFAULT 0,       -- ileri + geri
    back_steps       bigint   NOT NULL DEFAULT 0,
    dummy_back_steps bigint   NOT NULL DEFAULT 0,
    solve_ms         bigint   NOT NULL DEFAULT 0,       -- saf cozme suresi
    save_ms          bigint   NOT NULL DEFAULT 0,       -- checkpoint kayit suresi (cozme suresine dahil degil)
    checkpoint_rows  integer  NOT NULL DEFAULT 0,
    restart_count    integer  NOT NULL DEFAULT 0,
    machine_id       smallint REFERENCES machine(id),
    started_at       timestamptz NOT NULL DEFAULT now(),
    finished_at      timestamptz,
    PRIMARY KEY (grid_map_id, algorithm_id, start_x, start_y)
);

CREATE TABLE IF NOT EXISTS batch_checkpoint (
    grid_map_id      smallint NOT NULL,
    algorithm_id     smallint NOT NULL,
    start_x          smallint NOT NULL,
    start_y          smallint NOT NULL,
    steps            bigint   NOT NULL,                 -- kare icinde hep artar, satiri tanimlar
    solutions        bigint   NOT NULL,
    back_steps       bigint   NOT NULL,
    dummy_back_steps bigint   NOT NULL,
    solve_ms         bigint   NOT NULL,                 -- karenin basindan beri
    save_ms          bigint   NOT NULL,
    path             bytea    NOT NULL,                 -- path[k] = x * sutun + y, 1 byte/kare
    visited_dirs     bytea,                             -- sadece 1. ve 2. algoritma (bkz. solving_checkpoint)
    exit_located     boolean,
    one_way_list     bytea,
    locked_back_lose boolean,
    created_at       timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (grid_map_id, algorithm_id, start_x, start_y, steps),
    FOREIGN KEY (grid_map_id, algorithm_id, start_x, start_y) REFERENCES batch_square
);

-- Biten kosularin kalici istatistigi; site bunu okuyacak.
CREATE TABLE IF NOT EXISTS batch_result (
    grid_map_id       smallint NOT NULL REFERENCES grid_map(id),
    algorithm_id      smallint NOT NULL REFERENCES solving_algorithm(id),
    run_map_type_id   smallint NOT NULL REFERENCES run_map_type(id),
    square_count      integer  NOT NULL,
    visited_solutions bigint   NOT NULL,                -- gezilen karelerde bulunan
    total_solutions   bigint   NOT NULL,                -- tum tahta (UNIQUE ise carpanlarla)
    steps             bigint   NOT NULL,
    back_steps        bigint   NOT NULL,
    dummy_back_steps  bigint   NOT NULL,
    solve_ms          bigint   NOT NULL,
    solve_text        text     NOT NULL,                -- "785 saat 15 dakika 30 saniye"
    save_ms           bigint   NOT NULL,
    checkpoint_rows   bigint   NOT NULL,
    restart_count     integer  NOT NULL,
    machine_id        smallint REFERENCES machine(id),  -- birden fazla bilgisayarsa NULL
    started_at        timestamptz NOT NULL,
    finished_at       timestamptz NOT NULL,
    PRIMARY KEY (grid_map_id, algorithm_id, run_map_type_id)
);

COMMIT;
