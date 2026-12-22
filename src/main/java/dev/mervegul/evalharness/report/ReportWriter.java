package dev.mervegul.evalharness.report;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import dev.mervegul.evalharness.model.CaseResult;
import dev.mervegul.evalharness.model.RunReport;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Prints the run to the console and saves it so the next run has something to diff against. */
public final class ReportWriter {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private ReportWriter() {
    }

    public static void printConsole(RunReport report) {
        System.out.println();
        System.out.println("model        " + report.getModel());
        System.out.println("judge        " + report.getJudgeModel());
        System.out.println("dataset      " + report.getDataset());
        System.out.println();
        System.out.printf("%-14s %-16s %-7s %-9s %-6s %s%n",
                "CASE", "CATEGORY", "RESULT", "COVERAGE", "SCEN", "NOTES");

        for (CaseResult r : report.getResults()) {
            String notes;
            if (r.getError() != null) {
                notes = "ERROR " + r.getError();
            } else if (!r.getStructuralFailures().isEmpty()) {
                notes = String.join("; ", r.getStructuralFailures());
            } else if (!r.getUncovered().isEmpty()) {
                notes = "uncovered: " + String.join("; ", r.getUncovered());
            } else {
                notes = "";
            }
            if (notes.length() > 70) {
                notes = notes.substring(0, 67) + "...";
            }

            System.out.printf("%-14s %-16s %-7s %-9s %-6d %s%n",
                    r.getId(),
                    truncate(r.getCategory(), 16),
                    r.isPassed() ? "pass" : "FAIL",
                    String.format("%d/%d", r.getCoveredBehaviors(), r.getExpectedBehaviors()),
                    r.getScenarioCount(),
                    notes);
        }

        System.out.println();
        System.out.println("by category");
        for (Map.Entry<String, int[]> e : byCategory(report).entrySet()) {
            int[] counts = e.getValue();
            System.out.printf("  %-18s %d/%d%n", e.getKey(), counts[0], counts[1]);
        }

        System.out.println();
        System.out.printf("pass rate        %.1f%%  (%d/%d, gate %.0f%%)%n",
                report.passRate() * 100.0, report.passedCount(), report.total(),
                report.getPassThreshold() * 100.0);
        System.out.printf("coverage recall  %.1f%%%n", report.meanCoverageRecall() * 100.0);
    }

    private static Map<String, int[]> byCategory(RunReport report) {
        Map<String, int[]> map = new LinkedHashMap<>();
        for (CaseResult r : report.getResults()) {
            String key = r.getCategory() == null ? "uncategorised" : r.getCategory();
            int[] counts = map.get(key);
            if (counts == null) {
                counts = new int[2];
                map.put(key, counts);
            }
            counts[1]++;
            if (r.isPassed()) {
                counts[0]++;
            }
        }
        return map;
    }

    public static File writeJson(RunReport report, File outDir) throws IOException {
        if (!outDir.exists() && !outDir.mkdirs()) {
            throw new IOException("could not create " + outDir);
        }
        File out = new File(outDir, report.getRunId() + ".json");
        MAPPER.writeValue(out, report);
        return out;
    }

    public static RunReport readJson(File file) throws IOException {
        return MAPPER.readValue(file, RunReport.class);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
