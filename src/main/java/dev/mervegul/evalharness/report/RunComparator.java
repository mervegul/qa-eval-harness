package dev.mervegul.evalharness.report;

import dev.mervegul.evalharness.model.CaseResult;
import dev.mervegul.evalharness.model.RunReport;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The point of saving runs. A prompt change that lifts the overall number while
 * breaking three cases is a regression, and only a diff shows it.
 */
public final class RunComparator {

    private RunComparator() {
    }

    public static void printDiff(RunReport baseline, RunReport current) {
        Map<String, CaseResult> before = index(baseline);
        Map<String, CaseResult> after = index(current);

        List<String> regressions = new ArrayList<>();
        List<String> fixes = new ArrayList<>();
        List<String> added = new ArrayList<>();

        for (Map.Entry<String, CaseResult> e : after.entrySet()) {
            CaseResult now = e.getValue();
            CaseResult was = before.get(e.getKey());
            if (was == null) {
                added.add(e.getKey());
            } else if (was.isPassed() && !now.isPassed()) {
                regressions.add(e.getKey());
            } else if (!was.isPassed() && now.isPassed()) {
                fixes.add(e.getKey());
            }
        }

        List<String> removed = new ArrayList<>();
        for (String id : before.keySet()) {
            if (!after.containsKey(id)) {
                removed.add(id);
            }
        }

        System.out.println();
        System.out.println("compared against " + baseline.getRunId());
        System.out.printf("  pass rate        %.1f%%  ->  %.1f%%%n",
                baseline.passRate() * 100.0, current.passRate() * 100.0);
        System.out.printf("  coverage recall  %.1f%%  ->  %.1f%%%n",
                baseline.meanCoverageRecall() * 100.0, current.meanCoverageRecall() * 100.0);
        printList("  broke", regressions);
        printList("  fixed", fixes);
        printList("  new", added);
        printList("  gone", removed);

        if (regressions.isEmpty()) {
            System.out.println("  no regressions");
        }
    }

    public static boolean hasRegressions(RunReport baseline, RunReport current) {
        Map<String, CaseResult> before = index(baseline);
        for (CaseResult now : current.getResults()) {
            CaseResult was = before.get(now.getId());
            if (was != null && was.isPassed() && !now.isPassed()) {
                return true;
            }
        }
        return false;
    }

    private static void printList(String label, List<String> ids) {
        if (!ids.isEmpty()) {
            System.out.println(label + "  " + String.join(", ", ids));
        }
    }

    private static Map<String, CaseResult> index(RunReport report) {
        Map<String, CaseResult> map = new LinkedHashMap<>();
        for (CaseResult r : report.getResults()) {
            map.put(r.getId(), r);
        }
        return map;
    }
}
