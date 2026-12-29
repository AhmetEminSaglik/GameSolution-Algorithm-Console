package batch;

import game.RunMapType;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * {@code --batch [--algo=3,2,1] [--grid=5,6,7] [--map=unique,all] [--keep-alive]}; parantezdekiler varsayilan.
 * Algoritmalar ve tahtalar yazildigi sirayla kosar.
 * {@code --keep-alive}: isler bitince cikmaz, durdurulmayi bekler (container yeniden baslatip durmasin diye).
 */
record BatchOptions(List<BatchAlgorithm> algorithms, List<Integer> sizes, List<RunMapType> types, boolean keepAlive) {

    static BatchOptions parse(String[] args) {
        String algorithms = "3,2,1";
        String sizes = "5,6,7";
        String types = "unique,all";
        boolean keepAlive = false;
        for (String arg : args) {
            if (arg.startsWith("--algo=")) {
                algorithms = arg.substring("--algo=".length());
            } else if (arg.startsWith("--grid=")) {
                sizes = arg.substring("--grid=".length());
            } else if (arg.startsWith("--map=")) {
                types = arg.substring("--map=".length());
            } else if (arg.equals("--keep-alive")) {
                keepAlive = true;
            } else if (!arg.equals("--batch")) {
                throw new IllegalArgumentException("Bilinmeyen secenek: " + arg);
            }
        }
        return new BatchOptions(split(algorithms, BatchAlgorithm::parse), split(sizes, BatchOptions::size),
                split(types, BatchOptions::type), keepAlive);
    }

    private static <T> List<T> split(String list, Function<String, T> parse) {
        return Arrays.stream(list.split(",")).map(String::trim).map(parse).distinct().toList();
    }

    /** "7" ya da "7x7". */
    private static int size(String raw) {
        String[] sides = raw.toLowerCase().split("x");
        int size = Integer.parseInt(sides[0]);
        if (sides.length > 2 || sides.length == 2 && Integer.parseInt(sides[1]) != size || size < 5 || size > 8) {
            throw new IllegalArgumentException("Sirali kosu 5x5 ile 8x8 arasi kare tahta ister: " + raw);
        }
        return size;
    }

    private static RunMapType type(String raw) {
        RunMapType type = RunMapType.parse(raw);
        if (type == null) {
            throw new IllegalArgumentException("Tarama unique ya da all olmali: " + raw);
        }
        return type;
    }
}
