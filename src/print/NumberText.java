package print;

/** Buyuk sayilari okunur yazar: 1234567 → "1_234_567". */
public final class NumberText {

    private NumberText() {
    }

    public static String of(long number) {
        return String.format(java.util.Locale.ROOT, "%,d", number).replace(',', '_');
    }
}
