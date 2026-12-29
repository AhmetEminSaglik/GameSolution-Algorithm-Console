import game.RunMapType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import support.GameHarness;
import support.GameHarness.Result;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * "Golden master" / karakterizasyon testi.
 *
 * <p>Buradaki sayılar (12_400 / 1_023_656 / ...) matematiksel "doğru cevap"
 * OLARAK İDDİA EDİLMİYOR. Bunlar bugünkü kodun ÜRETTİĞİ değerler.
 * Testin işi: davranışı DEĞİŞTİRMEMESİ gereken bir refactor (enum'a geçiş,
 * cast temizliği, şişkin sınıfı bölme) bu değerlerden birini oynatırsa
 * <b>anında ve gürültülü şekilde patlamak</b>.
 *
 * <p>Sayının "doğru" olup olmadığını ayrı bir mekanizma kontrol ediyor:
 * {@link IndependentSolutionCountTest} (bağımsız brute-force) ve aşağıdaki
 * {@link #twoAlgorithms_agreeOnSolutionCount_5x5()} (iki bağımsız algoritmanın
 * aynı sayıda çözüm bulması).
 *
 * <p>dummyBackStep / totalBackStep algoritmaya ÖZGÜ verimlilik sayaçlarıdır;
 * iki algoritma için farklı olması NORMAL. Her biri kendi golden değerine sabitlenir.
 */
class GameRegressionTest {

    @Test
    void firstSolution_5x5_behaviourIsUnchanged() {
        Result r = GameHarness.runRobot(5, GameHarness.FIRST_SOLUTION, RunMapType.ALL);
        assertEquals(12_400L, r.totalSolved(), "toplam cozum");
        assertEquals(4_809_736L, r.roundCounter(), "round counter (while dongu)");
        assertEquals(603_928L, r.dummyBackStep(), "dummy back step");
        assertEquals(2_404_856L, r.totalBackStep(), "total back step");
    }

    @Test
    void secondSolution_5x5_behaviourIsUnchanged() {
        Result r = GameHarness.runRobot(5, GameHarness.SECOND_SOLUTION, RunMapType.ALL);
        assertEquals(12_400L, r.totalSolved(), "toplam cozum");
        assertEquals(1_023_656L, r.roundCounter(), "round counter (while dongu)");
        assertEquals(83_076L, r.dummyBackStep(), "dummy back step");
        assertEquals(511_816L, r.totalBackStep(), "total back step");
    }

    /** UNIQUE: 6 kare gezilir, simetri çarpanlarıyla toplam yine tüm tahtayı vermeli. */
    @Test
    void uniqueScan_5x5_multipliersGiveWholeBoard() {
        for (int solution : new int[]{GameHarness.FIRST_SOLUTION, GameHarness.SECOND_SOLUTION}) {
            Result r = GameHarness.runRobot(5, solution, RunMapType.UNIQUE);
            assertEquals(2_816L, r.totalSolved(), "gezilen karelerdeki cozum");
            assertEquals(12_400L, r.wholeBoardTotal(), "carpanlarla tum tahta");
        }
    }

    /** Dikdörtgende 8 simetri yok: UNIQUE istense de tüm kareler gezilmeli. */
    @Test
    void uniqueScan_isIgnoredOnRectangle_5x6() {
        Result r = GameHarness.runRobot(5, 6, GameHarness.SECOND_SOLUTION, RunMapType.UNIQUE);
        assertEquals(113_456L, r.totalSolved());
    }

    /**
     * İki bağımsız algoritma aynı toplam çözüm sayısını bulmalı.
     * Bulmazlarsa en az birinde bug var — "doğru cevabı" bilmeden yakalanır.
     */
    @Test
    void twoAlgorithms_agreeOnSolutionCount_5x5() {
        long first = GameHarness.runRobot(5, GameHarness.FIRST_SOLUTION, RunMapType.ALL).totalSolved();
        long second = GameHarness.runRobot(5, GameHarness.SECOND_SOLUTION, RunMapType.ALL).totalSolved();
        assertEquals(first, second,
                "1. ve 2. algoritma 5x5'te ayni sayida cozum bulmali (bulmuyorsa birinde hata var)");
    }

    /** 6x6: yavaş (2. algoritma ~19 dk, 1. algoritma saatler). Normalde atlanır. */
    @Test
    @Tag("slow")
    void twoAlgorithms_agreeOnSolutionCount_6x6() {
        long first = GameHarness.runRobot(6, GameHarness.FIRST_SOLUTION, RunMapType.ALL).totalSolved();
        long second = GameHarness.runRobot(6, GameHarness.SECOND_SOLUTION, RunMapType.ALL).totalSolved();
        assertEquals(first, second, "6x6'da iki algoritma ayni sayida cozum bulmali");
    }
}
