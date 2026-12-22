package dev.mervegul.evalharness.client;

import dev.mervegul.evalharness.model.EvalCase;
import dev.mervegul.evalharness.model.GeneratedTestPlan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Offline stand-in for the model. It writes a plan that is structurally sound and
 * covers some of the expected behaviours but not all of them, deterministically per
 * case, so a --stub run produces a realistic mix of passes and failures. Use it to
 * check the pipeline, the gate and the run diff without spending anything.
 */
public class StubModelClient implements ModelClient {

    private static final List<String> FILLER_TYPES =
            Arrays.asList("positive", "negative", "boundary", "security", "integration");

    /** Fraction of expected behaviours the stub pretends to cover, per case. */
    private final double coverage;

    public StubModelClient() {
        this(0.8);
    }

    public StubModelClient(double coverage) {
        this.coverage = coverage;
    }

    @Override
    public GeneratedTestPlan generatePlan(EvalCase evalCase) {
        List<GeneratedTestPlan.GeneratedScenario> scenarios = new ArrayList<>();

        // Echo some of the expected behaviours so the keyword judge can find them.
        List<String> behaviors = evalCase.getMustCover();
        int covered = (int) Math.round(behaviors.size() * adjustedCoverage(evalCase));
        for (int i = 0; i < covered && i < behaviors.size(); i++) {
            String behavior = behaviors.get(i);
            scenarios.add(scenario(
                    "Verify: " + behavior,
                    FILLER_TYPES.get(i % FILLER_TYPES.size()),
                    behavior,
                    Arrays.asList("Set up the preconditions", "Exercise the behaviour", "Check the outcome")));
        }

        // Make sure every required type shows up, so structural checks pass.
        Set<String> present = new LinkedHashSet<>();
        for (GeneratedTestPlan.GeneratedScenario s : scenarios) {
            present.add(s.getType());
        }
        for (String required : evalCase.getRequiredTypes()) {
            if (!present.contains(required)) {
                scenarios.add(scenario(
                        "Additional " + required + " check for " + evalCase.getId(),
                        required,
                        "The system behaves correctly under this condition.",
                        Arrays.asList("Set up the preconditions", "Run the check")));
                present.add(required);
            }
        }

        // Pad up to the minimum the case asks for.
        int filler = 1;
        while (scenarios.size() < evalCase.getMinScenarios()) {
            scenarios.add(scenario(
                    "Supplementary check " + filler + " for " + evalCase.getId(),
                    FILLER_TYPES.get(filler % FILLER_TYPES.size()),
                    "The system behaves correctly under this condition.",
                    Arrays.asList("Set up the preconditions", "Run the check")));
            filler++;
        }

        GeneratedTestPlan plan = new GeneratedTestPlan();
        plan.setScenarios(scenarios);
        return plan;
    }

    /** Vary coverage per case so a stub run is not uniformly pass or uniformly fail. */
    private double adjustedCoverage(EvalCase evalCase) {
        int spread = Math.abs(evalCase.getId().hashCode()) % 5;
        return Math.max(0.0, Math.min(1.0, coverage - (spread * 0.1)));
    }

    private GeneratedTestPlan.GeneratedScenario scenario(String title, String type,
                                                         String expected, List<String> steps) {
        GeneratedTestPlan.GeneratedScenario s = new GeneratedTestPlan.GeneratedScenario();
        s.setTitle(title);
        s.setType(type);
        s.setExpectedResult(expected);
        s.setSteps(new ArrayList<>(steps));
        return s;
    }

    @Override
    public String name() {
        return "stub";
    }
}
