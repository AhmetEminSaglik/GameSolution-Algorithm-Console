package game.gamerepo;

public class Model {

    private String gameMapAreaName;
    private int gameSquares[][];
    private boolean visitedAreas[][];

    public int[][] getGameSquares() {
        return gameSquares;
    }

    public void setGameSquares(int[][] gameSquares) {
        this.gameSquares = gameSquares;
        this.path = new int[getTotalSquareCount()];
    }

    public boolean[][] getVisitedAreas() {
        return visitedAreas;
    }

    public void setVisitedAreas(boolean[][] visitedAreas) {
        this.visitedAreas = visitedAreas;
    }

    /** Gidilen yol: {@code path[k-1]} = k. adimin karesi (x * colCount + y). Geri donerken tahta taranmaz. */
    private int[] path = new int[0];

    /** Kareye adim numarasini yazar ve yola ekler. */
    public void placeStep(int step, int x, int y) {
        gameSquares[x][y] = step;
        path[step - 1] = x * getColCount() + y;
    }

    public void clearSquare(int x, int y) {
        gameSquares[x][y] = 0;
    }

    /** {@code step} numarali adimin karesi: x * colCount + y. */
    public int cellAtStep(int step) {
        return path[step - 1];
    }

    /** Kare tahtanin icinde mi ve henuz gezilmemis mi? */
    public boolean isFree(int x, int y) {
        return x >= 0 && y >= 0 && x < visitedAreas.length && y < visitedAreas[x].length && !visitedAreas[x][y];
    }

    public String getGameMapAreaName() {
        return gameSquares.length + "x" + gameSquares[0].length;
    }

    /** Satir (dikey) sayisi. gameSquares[x][y] icin x'in ust siniri. */
    public int getRowCount() {
        return gameSquares.length;
    }

    /** Sutun (yatay) sayisi. gameSquares[x][y] icin y'nin ust siniri. */
    public int getColCount() {
        return gameSquares[0].length;
    }

    /** Toplam kare sayisi (satir * sutun). Oyunun bitis adimi bu degere esittir. */
    public int getTotalSquareCount() {
        return getRowCount() * getColCount();
    }
}
