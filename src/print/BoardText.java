package print;

/** Tahtayi metne cevirir. Kuzey yukarida: y yukari dogru, x saga dogru artar. */
public final class BoardText {

    private BoardText() {
    }

    public static String of(int[][] board) {
        StringBuilder text = new StringBuilder();
        for (int y = board[0].length - 1; y >= 0; y--) {
            for (int[] column : board) {
                text.append(column[y] == 0 ? "|   |" : String.format("|%2d |", column[y]));
            }
            text.append('\n');
        }
        return text.toString();
    }
}
