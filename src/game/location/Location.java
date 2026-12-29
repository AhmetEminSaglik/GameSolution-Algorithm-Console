package game.location;

/** Oyuncunun durdugu kare. Kosu boyunca tek nesne kullanilir, her hamlede yeniden uretilmez. */
public class Location {

    private int x;
    private int y;

    public void set(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
