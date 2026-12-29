package game.play.checkpoint;

/**
 * Tek bir baslangic karesini cozerken kalinan yer ve o ana kadarki sayaclar.
 *
 * @param path   baslangic karesinden itibaren gidilen kareler ({@code x * sutun + y}, kare basina 1 byte)
 * @param memory 1. ve 2. cozumun ek hafizasi; bitboard cozuculerde null, cunku yol yeterli
 */
public record SolverState(byte[] path, GameMemory memory,
                          long solutions, long steps, long backSteps, long dummyBackSteps) {

    /** Denenen yonler ve 2. cozumun cikis hafizasi; icerikleri {@code Algo2Snapshot} ile ayni bicimde. */
    public record GameMemory(byte[] visitedDirections, boolean exitLocated, byte[] oneWayList, boolean lockedBackLose) {
    }

    public static SolverState ofPath(byte[] path, long solutions, long steps, long backSteps, long dummyBackSteps) {
        return new SolverState(path, null, solutions, steps, backSteps, dummyBackSteps);
    }
}
