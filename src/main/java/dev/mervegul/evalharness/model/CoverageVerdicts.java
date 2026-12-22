package dev.mervegul.evalharness.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.ArrayList;
import java.util.List;

/** What the judge model returns: one verdict per expected behaviour. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CoverageVerdicts {

    @JsonPropertyDescription("One entry per expected behaviour, in the order given.")
    private List<Verdict> verdicts = new ArrayList<>();

    public List<Verdict> getVerdicts() {
        return verdicts;
    }

    public void setVerdicts(List<Verdict> verdicts) {
        this.verdicts = verdicts == null ? new ArrayList<Verdict>() : verdicts;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Verdict {

        @JsonPropertyDescription("The expected behaviour being judged, copied verbatim.")
        private String expectedBehavior;

        @JsonPropertyDescription("True only if a scenario in the plan actually exercises this behaviour.")
        private boolean covered;

        @JsonPropertyDescription("Title of the scenario that covers it, or empty when nothing does.")
        private String matchedScenario;

        @JsonPropertyDescription("One sentence explaining the decision.")
        private String reason;

        public String getExpectedBehavior() {
            return expectedBehavior;
        }

        public void setExpectedBehavior(String expectedBehavior) {
            this.expectedBehavior = expectedBehavior;
        }

        public boolean isCovered() {
            return covered;
        }

        public void setCovered(boolean covered) {
            this.covered = covered;
        }

        public String getMatchedScenario() {
            return matchedScenario;
        }

        public void setMatchedScenario(String matchedScenario) {
            this.matchedScenario = matchedScenario;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
