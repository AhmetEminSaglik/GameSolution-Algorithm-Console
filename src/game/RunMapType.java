package game;

/** Kosunun hangi baslangic karelerini gezecegi. DB karsiligi: {@code persistence.RunMapTypeIds}. */
public enum RunMapType {
    /** Tum N² baslangic karesi (simetri yok). */
    ALL(1, "Tum baslangic kareleri gezilir (simetri yok)."),
    /** Sadece simetrinin temel bolgesi (0 <= y <= x <= half); toplam carpanlarla bulunur. */
    UNIQUE(2, "Sadece simetrinin temel bolgesi gezilir (0 <= y <= x <= half); toplam carpanlarla bulunur.");

    private final int id;
    private final String description;

    RunMapType(int id, String description) {
        this.id = id;
        this.description = description;
    }

    public int id() {
        return id;
    }

    public String description() {
        return description;
    }

    /** UNIQUE'in carpanlari kare tahtanin 8 simetrisine dayanir; dikdortgende sonuc yanlis olur, ALL'a doner. */
    public RunMapType validFor(int rows, int cols) {
        return rows == cols ? this : ALL;
    }

    /**
     * Bu kareden baslayan cozumler toplamda kac kez sayilmali. 0 = bu kareden baslama.
     * ALL'da hep 1; UNIQUE'te kare, simetriyle temsil ettigi 1, 4 ya da 8 kareyi sayar.
     */
    public int multiplier(int size, int x, int y) {
        if (this == ALL) {
            return 1;
        }
        int half = (size - 1) / 2;
        if (y > x || x > half) {
            return 0;
        }
        boolean onMiddleLine = size % 2 == 1 && x == half;
        if (onMiddleLine && y == half) {
            return 1;
        }
        return x == y || onMiddleLine ? 4 : 8;
    }

    /** "1"/"all" → ALL, "2"/"unique" → UNIQUE; bos ya da bilinmeyen → null. */
    public static RunMapType parse(String raw) {
        if (raw == null) {
            return null;
        }
        return switch (raw.trim().toLowerCase()) {
            case "1", "all" -> ALL;
            case "2", "unique" -> UNIQUE;
            default -> null;
        };
    }
}
