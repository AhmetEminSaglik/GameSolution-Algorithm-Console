package print;

public interface PrintAble {

    void write(String text);

    void append(String text);

    /** Hicbir yere yazmaz: kisi modu, testler ve sadece sayan araclar. */
    PrintAble NONE = new PrintAble() {
        @Override public void write(String text) { }
        @Override public void append(String text) { }
    };
}
