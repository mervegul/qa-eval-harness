package dev.mervegul.evalharness.score;

import dev.mervegul.evalharness.model.EvalCase;
import dev.mervegul.evalharness.model.GeneratedTestPlan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Everything that can be decided without asking a model. Cheap, repeatable, and it
 * catches most of what goes wrong, so run it before spending a judge call.
 */
public final class DeterministicChecks {

    private static final Set<String> ALLOWED_TYPES = new HashSet<>(Arrays.asList(
            "positive", "negative", "boundary", "security", "integration"));

    private DeterministicChecks() {
    }

    public static List<String> run(EvalCase evalCase, GeneratedTestPlan plan) {
        List<String> failures = new ArrayList<>();

        if (plan == null || plan.getScenarios().isEmpty()) {
            failures.add("no scenarios returned");
            return failures;
        }

        List<GeneratedTestPlan.GeneratedScenario> scenarios = plan.getScenarios();

        if (scenarios.size() < evalCase.getMinScenarios()) {
            failures.add("expected at least " + evalCase.getMinScenarios()
                    + " scenarios, got " + scenarios.size());
        }

        Set<String> seenTitles = new HashSet<>();
        Set<String> presentTypes = new HashSet<>();

        for (int i = 0; i < scenarios.size(); i++) {
            GeneratedTestPlan.GeneratedScenario s = scenarios.get(i);
            String label = "scenario " + (i + 1);

            if (isBlank(s.getTitle())) {
                failures.add(label + " has no title");
            } else if (!seenTitles.add(s.getTitle().trim().toLowerCase(Locale.ROOT))) {
                failures.add("duplicate title: " + s.getTitle().trim());
            }

            if (s.getSteps().isEmpty()) {
                failures.add(label + " has no steps");
            } else {
                for (String step : s.getSteps()) {
                    if (isBlank(step)) {
                        failures.add(label + " has an empty step");
                        break;
                    }
                }
            }

            if (isBlank(s.getExpectedResult())) {
                failures.add(label + " has no expected result");
            }

            String type = s.getType() == null ? "" : s.getType().trim().toLowerCase(Locale.ROOT);
            if (!ALLOWED_TYPES.contains(type)) {
                failures.add(label + " has unknown type: " + s.getType());
            } else {
                presentTypes.add(type);
            }
        }

        for (String required : evalCase.getRequiredTypes()) {
            String want = required.trim().toLowerCase(Locale.ROOT);
            if (!presentTypes.contains(want)) {
                failures.add("missing a " + want + " scenario");
            }
        }

        return failures;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
