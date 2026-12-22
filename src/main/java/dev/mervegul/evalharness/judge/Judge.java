package dev.mervegul.evalharness.judge;

import dev.mervegul.evalharness.model.CoverageVerdicts;
import dev.mervegul.evalharness.model.EvalCase;
import dev.mervegul.evalharness.model.GeneratedTestPlan;

/**
 * Decides whether the generated plan actually exercises each expected behaviour.
 * Keyword matching gets this wrong constantly, which is why it is a model call.
 */
public interface Judge {

    CoverageVerdicts judge(EvalCase evalCase, GeneratedTestPlan plan);

    String name();
}
