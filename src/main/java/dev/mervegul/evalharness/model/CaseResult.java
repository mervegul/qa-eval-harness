package dev.mervegul.evalharness.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/** Scored outcome for one dataset case. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CaseResult {

    private String id;
    private String category;
    private boolean passed;

    /** Deterministic check failures. Empty means the structure was sound. */
    private List<String> structuralFailures = new ArrayList<>();

    /** Expected behaviours the judge found nothing for. */
    private List<String> uncovered = new ArrayList<>();

    private int expectedBehaviors;
    private int coveredBehaviors;
    private int scenarioCount;
    private long latencyMs;

    /** Set when the call or the parse blew up rather than the plan being wrong. */
    private String error;

    public double coverageRecall() {
        if (expectedBehaviors == 0) {
            return 1.0;
        }
        return (double) coveredBehaviors / (double) expectedBehaviors;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isPassed() {
        return passed;
    }

    public void setPassed(boolean passed) {
        this.passed = passed;
    }

    public List<String> getStructuralFailures() {
        return structuralFailures;
    }

    public void setStructuralFailures(List<String> structuralFailures) {
        this.structuralFailures = structuralFailures;
    }

    public List<String> getUncovered() {
        return uncovered;
    }

    public void setUncovered(List<String> uncovered) {
        this.uncovered = uncovered;
    }

    public int getExpectedBehaviors() {
        return expectedBehaviors;
    }

    public void setExpectedBehaviors(int expectedBehaviors) {
        this.expectedBehaviors = expectedBehaviors;
    }

    public int getCoveredBehaviors() {
        return coveredBehaviors;
    }

    public void setCoveredBehaviors(int coveredBehaviors) {
        this.coveredBehaviors = coveredBehaviors;
    }

    public int getScenarioCount() {
        return scenarioCount;
    }

    public void setScenarioCount(int scenarioCount) {
        this.scenarioCount = scenarioCount;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
