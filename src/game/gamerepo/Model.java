package game.gamerepo;

/** Oyun tahtasi: hangi karede kacinci adim var, hangi kareler dolu, gidilen yol. */
public class Model {

    private int[][] gameSquares;
    private boolean[][] visitedAreas;
    /** Gidilen yol: {@code path[k-1]} = k. adimin karesi (x * colCount + y). Geri donerken tahta taranmaz. */
    private int[] path;

    public Model(int rowCount, int colCount) {
        gameSquares = new int[rowCount][colCount];
        clearBoard();
    }

    public void clearBoard() {
        int rows = getRowCount();
        int cols = getColCount();
        gameSquares = new int[rows][cols];
        visitedAreas = new boolean[rows][cols];
        path = new int[rows * cols];
    }

    /** Kareye adim numarasini yazar, dolu isaretler ve yola ekler. */
    public void placeStep(int step, int x, int y) {
        gameSquares[x][y] = step;
        visitedAreas[x][y] = true;
        path[step - 1] = x * getColCount() + y;
    }

    public void clearSquare(int x, int y) {
        gameSquares[x][y] = 0;
        visitedAreas[x][y] = false;
    }

    /** {@code step} numarali adimin karesi: x * colCount + y. */
    public int cellAtStep(int step) {
        return path[step - 1];
    }

    /** Kare tahtanin icinde mi ve henuz gezilmemis mi? */
    public boolean isFree(int x, int y) {
        return x >= 0 && y >= 0 && x < visitedAreas.length && y < visitedAreas[x].length && !visitedAreas[x][y];
    }

    public int[][] getGameSquares() {
        return gameSquares;
    }

    public String getGameMapAreaName() {
        return getRowCount() + "x" + getColCount();
    }

    /** Satir sayisi. gameSquares[x][y] icin x'in ust siniri. */
    public int getRowCount() {
        return gameSquares.length;
    }

    /** Sutun sayisi. gameSquares[x][y] icin y'nin ust siniri. */
    public int getColCount() {
        return gameSquares[0].length;
    }

    /** Toplam kare sayisi (satir * sutun). Oyunun bitis adimi bu degere esittir. */
    public int getTotalSquareCount() {
        return getRowCount() * getColCount();
    }
}
