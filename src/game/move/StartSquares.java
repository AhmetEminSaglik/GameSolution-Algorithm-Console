package game.move;

import game.Game;
import game.RunMapType;
import game.gamerepo.Model;
import game.gamerepo.player.Player;
import print.NumberText;

/**
 * Baslangic karelerini sirayla dolasir. {@link RunMapType#ALL} tum tahtayi,
 * {@link RunMapType#UNIQUE} sadece simetrinin temel bolgesini (0 <= y <= x <= half) gezer;
 * orn. 7x7'de 49 yerine 10 kare. Kalan karelerin sonucu simetri carpanlariyla bulunur.
 */
public class StartSquares {

    private final Game game;

    public StartSquares(Game game) {
        this.game = game;
    }

    /** Tahtayi bosaltip oyuncuyu (x, y) karesine 1. adimla koyar. */
    public void placePlayerAt(int x, int y) {
        Player player = game.getPlayer();
        game.getModel().clearBoard();
        player.clearVisitedDirections();
        player.getLocation().set(x, y);
        player.setStep(1);
        game.getModel().placeStep(1, x, y);
    }

    void moveToNext() {
        int x = game.getPlayer().getLocation().getX() + 1;
        int y = game.getPlayer().getLocation().getY();
        if (x > lastX()) {
            y++;
            x = game.getRunMapType() == RunMapType.ALL ? 0 : y;
        }
        if (y > lastY()) {
            throw new IllegalStateException("Gezilecek baslangic karesi kalmadi (" + game.getRunMapType() + ")");
        }
        placePlayerAt(x, y);
    }

    public boolean isLast() {
        return game.getPlayer().getLocation().getX() == lastX() && game.getPlayer().getLocation().getY() == lastY();
    }

    private int lastX() {
        int rows = game.getModel().getRowCount();
        return game.getRunMapType() == RunMapType.ALL ? rows - 1 : (rows - 1) / 2;
    }

    private int lastY() {
        int cols = game.getModel().getColCount();
        return game.getRunMapType() == RunMapType.ALL ? cols - 1 : (cols - 1) / 2;
    }

    /** Bu baslangic karesi bitti: cozum sayisini dosyaya yazar, tum tahta toplamina carpaniyla ekler. */
    public void finishCurrent() {
        Player player = game.getPlayer();
        Model model = game.getModel();
        int x = player.getLocation().getX();
        int y = player.getLocation().getY();
        long solved = player.getSquareTotalSolvedValue();

        String text = "[" + x + "][" + y + "] = " + NumberText.of(solved) + "\n";
        if (x == model.getRowCount() - 1) {
            text += "\n";
        }
        player.getPrintableFileTotalScoreCount().append(text);
        player.getScore().addToWholeBoardTotal(solved * game.getRunMapType().multiplier(model.getRowCount(), x, y));
        player.resetSquareTotalSolvedValue();
    }
}
