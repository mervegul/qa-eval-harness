package dev.mervegul.evalharness.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape we ask the model to return. The SDK derives a JSON schema from this
 * class, so the model cannot hand back prose and the parse cannot drift.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class GeneratedTestPlan {

    @JsonPropertyDescription("Test scenarios covering the requirement.")
    private List<GeneratedScenario> scenarios = new ArrayList<>();

    public List<GeneratedScenario> getScenarios() {
        return scenarios;
    }

    public void setScenarios(List<GeneratedScenario> scenarios) {
        this.scenarios = scenarios == null ? new ArrayList<GeneratedScenario>() : scenarios;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GeneratedScenario {

        @JsonPropertyDescription("Short unique title for the scenario.")
        private String title;

        @JsonPropertyDescription("One of: positive, negative, boundary, security, integration.")
        private String type;

        @JsonPropertyDescription("Ordered steps a tester would follow.")
        private List<String> steps = new ArrayList<>();

        @JsonPropertyDescription("What the system must do if the scenario passes.")
        private String expectedResult;

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public List<String> getSteps() {
            return steps;
        }

        public void setSteps(List<String> steps) {
            this.steps = steps == null ? new ArrayList<String>() : steps;
        }

        public String getExpectedResult() {
            return expectedResult;
        }

        public void setExpectedResult(String expectedResult) {
            this.expectedResult = expectedResult;
        }
    }
}
