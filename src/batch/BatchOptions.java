package batch;

import game.RunMapType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * {@code --batch [--plan="..."] [--map=unique,all] [--keep-alive]}
 *
 * <p>Plan, bosluklarla ayrilmis adimlardir ve yazildigi sirayla kosar: {@code tahtalar:algoritmalar[@sure]}.
 * {@code 5,6:3,2,1} once 3 ile 5x5 ve 6x6'yi, sonra 2 ile, sonra 1 ile cozer. {@code 7:1@24h} 24 saat cozduyse
 * birakip siradakine gecer (h, m, s). {@code --keep-alive}: isler bitince cikmaz, durdurulmayi bekler
 * (container yeniden baslatip durmasin diye).
 */
record BatchOptions(List<BatchJob> jobs, boolean keepAlive) {

    static final String DEFAULT_PLAN = "5,6:3h,3,2,1 7:3h,3,2 10:3@24h 9:2@24h 7:1@24h 8:3h,3 9:3 8:2";

    static BatchOptions parse(String[] args) {
        String plan = DEFAULT_PLAN;
        String types = "unique,all";
        boolean keepAlive = false;
        for (String arg : args) {
            if (arg.startsWith("--plan=")) {
                plan = arg.substring("--plan=".length());
            } else if (arg.startsWith("--map=")) {
                types = arg.substring("--map=".length());
            } else if (arg.equals("--keep-alive")) {
                keepAlive = true;
            } else if (!arg.equals("--batch")) {
                throw new IllegalArgumentException("Bilinmeyen secenek: " + arg);
            }
        }
        List<RunMapType> runMapTypes = split(types, BatchOptions::type);
        List<BatchJob> jobs = new ArrayList<>();
        for (String step : plan.trim().split("\\s+")) {
            jobs.addAll(jobsOf(step, runMapTypes));
        }
        return new BatchOptions(jobs, keepAlive);
    }

    private static List<BatchJob> jobsOf(String step, List<RunMapType> types) {
        String[] parts = step.split("[:@]", -1);
        if (parts.length < 2 || parts.length > 3 || !step.startsWith(parts[0] + ":")) {
            throw new IllegalArgumentException("Plan adimi tahtalar:algoritmalar[@sure] olmali: '" + step + "'");
        }
        long limitMs = parts.length == 3 ? duration(parts[2]) : BatchJob.NO_LIMIT;
        List<BatchJob> jobs = new ArrayList<>();
        for (BatchAlgorithm algorithm : split(parts[1], BatchAlgorithm::parse)) {
            for (int size : split(parts[0], BatchOptions::size)) {
                if (!algorithm.supports(size)) {
                    throw new IllegalArgumentException(algorithm.key() + " en fazla 8x8 cozer: '" + step + "'");
                }
                jobs.addAll(BatchJob.of(algorithm, size, limitMs, types));
            }
        }
        return jobs;
    }

    private static <T> List<T> split(String list, Function<String, T> parse) {
        return Arrays.stream(list.split(",")).map(String::trim).map(parse).distinct().toList();
    }

    /** "7" ya da "7x7". */
    private static int size(String raw) {
        String[] sides = raw.toLowerCase().split("x");
        int size = Integer.parseInt(sides[0]);
        if (sides.length > 2 || sides.length == 2 && Integer.parseInt(sides[1]) != size || size < 5 || size > 10) {
            throw new IllegalArgumentException("Sirali kosu 5x5 ile 10x10 arasi kare tahta ister: " + raw);
        }
        return size;
    }

    private static long duration(String raw) {
        if (!raw.matches("[1-9]\\d{0,5}[hms]")) {
            throw new IllegalArgumentException("Sure 24h, 30m ya da 10s gibi olmali: '" + raw + "'");
        }
        long value = Long.parseLong(raw.substring(0, raw.length() - 1));
        return switch (raw.charAt(raw.length() - 1)) {
            case 'h' -> TimeUnit.HOURS.toMillis(value);
            case 'm' -> TimeUnit.MINUTES.toMillis(value);
            default -> TimeUnit.SECONDS.toMillis(value);
        };
    }

    private static RunMapType type(String raw) {
        RunMapType type = RunMapType.parse(raw);
        if (type == null) {
            throw new IllegalArgumentException("Tarama unique ya da all olmali: " + raw);
        }
        return type;
    }
}
