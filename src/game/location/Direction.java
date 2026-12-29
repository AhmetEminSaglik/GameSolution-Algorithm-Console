package game.location;

/**
 * 8 hareket yonu + geri adim. Bir yon hakkinda bilinmesi gereken her sey burada:
 * tahtada ne kadar kaydirdigi ({@link #dx}, {@link #dy}) ve klavyedeki tusu.
 *
 * <p>Sira ONEMLI: {@link #ordinal()} hem cozuculerin deneme sirasi hem de
 * checkpoint'te / trie'de saklanan yon numarasidir. Degistirilirse eski kayitlar okunamaz.
 */
public enum Direction {
    NORTH(0, 3, 8),
    NORTH_EAST(2, 2, 9),
    EAST(3, 0, 6),
    SOUTH_EAST(2, -2, 3),
    SOUTH(0, -3, 2),
    SOUTH_WEST(-2, -2, 1),
    WEST(-3, 0, 4),
    NORTH_WEST(-2, 2, 7),
    /** Geri adim. Kaymasi yok; hangi kareye donulecegini gidilen yol belirler. */
    BACK(0, 0, 5);

    /** Ileri gidilebilen 8 yon. {@code values()} her cagrida dizi kopyalar, bu yuzden bir kez alinir. */
    public static final Direction[] FORWARD = {
            NORTH, NORTH_EAST, EAST, SOUTH_EAST, SOUTH, SOUTH_WEST, WEST, NORTH_WEST
    };
    /** BACK dahil; checkpoint'in dir_count degeri. */
    public static final int COUNT = 9;

    public final int dx;
    public final int dy;
    private final int key;

    Direction(int dx, int dy, int key) {
        this.dx = dx;
        this.dy = dy;
        this.key = key;
    }

    /** Klavyenin sag tarafindaki rakam tuslari; karsiligi yoksa null. */
    public static Direction fromKey(int key) {
        for (Direction direction : values()) {
            if (direction.key == key) {
                return direction;
            }
        }
        return null;
    }
}
