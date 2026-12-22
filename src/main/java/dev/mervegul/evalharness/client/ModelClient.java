package dev.mervegul.evalharness.client;

import dev.mervegul.evalharness.model.EvalCase;
import dev.mervegul.evalharness.model.GeneratedTestPlan;

/** The thing under evaluation. Swappable so the harness itself can be tested offline. */
public interface ModelClient {

    GeneratedTestPlan generatePlan(EvalCase evalCase);

    String name();
}
