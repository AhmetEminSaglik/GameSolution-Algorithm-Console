package batch;

import print.NumberText;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Sonuclarin HTML, JSON ve CSV hali. Hepsi verilen sirayi korur: en yeni en ustte. */
final class ResultTables {

    private static final Path FOLDER = Path.of("rapor", "Batch");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.of("Europe/Istanbul"));

    private ResultTables() {
    }

    /** {@code rapor/Batch/sonuclar.*}; yazilamazsa kosu durmaz, sonuc zaten DB'dedir. */
    static void writeFiles(List<BatchResult> results) {
        try {
            Files.createDirectories(FOLDER);
            Files.writeString(FOLDER.resolve("sonuclar.html"), html(results));
            Files.writeString(FOLDER.resolve("sonuclar.json"), json(results));
            Files.writeString(FOLDER.resolve("sonuclar.csv"), csv(results));
        } catch (IOException e) {
            System.err.println("[batch] sonuc dosyalari yazilamadi: " + e.getMessage());
        }
    }

    static String html(List<BatchResult> results) {
        String cell = "<td style=\"padding:6px 10px;border-bottom:1px solid #ddd;white-space:nowrap;text-align:";
        StringBuilder out = new StringBuilder("<!DOCTYPE html><html lang=\"tr\"><head><meta charset=\"UTF-8\"></head>"
                + "<body style=\"font-family:Arial,sans-serif;font-size:14px;color:#222\">"
                + "<table style=\"border-collapse:collapse\"><tr style=\"background:#f0f3f6;text-align:left\">");
        for (String title : List.of("Çözüm", "Map", "Tarama", "Süre", "Bulunan çözüm", "Tüm tahta", "Toplam adım",
                "Geri adım", "Dummy adım", "DB kayıt süresi", "Bitiş")) {
            out.append("<th style=\"padding:6px 10px\">").append(title).append("</th>");
        }
        out.append("</tr>");
        for (BatchResult r : results) {
            out.append("<tr>");
            for (String text : List.of(r.algorithm(), r.map(), r.runMapType(), r.solveText())) {
                out.append(cell).append("left\">").append(escape(text)).append("</td>");
            }
            for (long number : new long[]{r.visitedSolutions(), r.totalSolutions(), r.steps(), r.backSteps(), r.dummyBackSteps()}) {
                out.append(cell).append("right\">").append(NumberText.of(number).replace('_', '.')).append("</td>");
            }
            out.append(cell).append("left\">").append(BatchResult.durationText(r.saveMs())).append("</td>");
            out.append(cell).append("left\">").append(TIME.format(r.finishedAt())).append("</td></tr>\n");
        }
        return out.append("</table></body></html>\n").toString();
    }

    static String json(List<BatchResult> results) {
        return results.stream().map(r -> fields(r).entrySet().stream()
                        .map(e -> "\"" + e.getKey() + "\": " + (e.getValue() instanceof Number ? e.getValue()
                                : "\"" + e.getValue().toString().replace("\\", "\\\\").replace("\"", "\\\"") + "\""))
                        .collect(Collectors.joining(", ", "  {", "}")))
                .collect(Collectors.joining(",\n", "[\n", "\n]\n"));
    }

    static String csv(List<BatchResult> results) {
        if (results.isEmpty()) {
            return "";
        }
        return String.join(",", fields(results.get(0)).keySet()) + "\n"
                + results.stream().map(r -> fields(r).values().stream()
                        .map(v -> v instanceof Number ? v.toString() : "\"" + v.toString().replace("\"", "\"\"") + "\"")
                        .collect(Collectors.joining(","))).collect(Collectors.joining("\n")) + "\n";
    }

    private static Map<String, Object> fields(BatchResult r) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("algorithm", r.algorithm());
        fields.put("map", r.map());
        fields.put("scan", r.runMapType());
        fields.put("solveTime", r.solveText());
        fields.put("solveMs", r.solveMs());
        fields.put("solutions", r.visitedSolutions());
        fields.put("wholeBoardSolutions", r.totalSolutions());
        fields.put("totalSteps", r.steps());
        fields.put("backSteps", r.backSteps());
        fields.put("dummyBackSteps", r.dummyBackSteps());
        fields.put("startSquares", r.squareCount());
        fields.put("dbSaveMs", r.saveMs());
        fields.put("checkpointRows", r.checkpointRows());
        fields.put("restartCount", r.restartCount());
        fields.put("machine", r.machine());
        fields.put("startedAt", r.startedAt());
        fields.put("finishedAt", r.finishedAt());
        return fields;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
