package dev.mervegul.evalharness.judge;

import dev.mervegul.evalharness.model.CoverageVerdicts;
import dev.mervegul.evalharness.model.EvalCase;
import dev.mervegul.evalharness.model.GeneratedTestPlan;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Offline judge for --stub runs. Deliberately crude: it looks for shared words.
 * It exists so the pipeline runs without an API key, and as the baseline that shows
 * why the model judge is worth paying for.
 */
public class KeywordJudge implements Judge {

    @Override
    public CoverageVerdicts judge(EvalCase evalCase, GeneratedTestPlan plan) {
        StringBuilder haystack = new StringBuilder();
        for (GeneratedTestPlan.GeneratedScenario s : plan.getScenarios()) {
            haystack.append(' ').append(s.getTitle());
            haystack.append(' ').append(s.getExpectedResult());
            for (String step : s.getSteps()) {
                haystack.append(' ').append(step);
            }
        }
        String text = haystack.toString().toLowerCase(Locale.ROOT);

        List<CoverageVerdicts.Verdict> verdicts = new ArrayList<>();
        for (String expected : evalCase.getMustCover()) {
            CoverageVerdicts.Verdict v = new CoverageVerdicts.Verdict();
            v.setExpectedBehavior(expected);
            v.setCovered(sharesEnoughWords(expected, text));
            v.setMatchedScenario("");
            v.setReason("keyword overlap only");
            verdicts.add(v);
        }

        CoverageVerdicts out = new CoverageVerdicts();
        out.setVerdicts(verdicts);
        return out;
    }

    private boolean sharesEnoughWords(String expected, String text) {
        String[] words = expected.toLowerCase(Locale.ROOT).split("[^a-z0-9]+");
        int hits = 0;
        int considered = 0;
        for (String w : words) {
            if (w.length() < 5) {
                continue;
            }
            considered++;
            if (text.contains(w)) {
                hits++;
            }
        }
        return considered > 0 && hits * 2 >= considered;
    }

    @Override
    public String name() {
        return "keyword";
    }
}
