package dev.mervegul.evalharness.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * One row of the golden dataset. The requirement is what we send to the model;
 * everything else is what we expect back and is never shown to it.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class EvalCase {

    private String id;
    private String category;
    private String requirement;
    private int minScenarios = 3;

    /** Behaviours the generated plan has to cover. Scored by the judge. */
    private List<String> mustCover = new ArrayList<>();

    /** Scenario types that have to appear at least once. Scored deterministically. */
    private List<String> requiredTypes = new ArrayList<>();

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

    public String getRequirement() {
        return requirement;
    }

    public void setRequirement(String requirement) {
        this.requirement = requirement;
    }

    public int getMinScenarios() {
        return minScenarios;
    }

    public void setMinScenarios(int minScenarios) {
        this.minScenarios = minScenarios;
    }

    public List<String> getMustCover() {
        return mustCover;
    }

    public void setMustCover(List<String> mustCover) {
        this.mustCover = mustCover == null ? new ArrayList<String>() : mustCover;
    }

    public List<String> getRequiredTypes() {
        return requiredTypes;
    }

    public void setRequiredTypes(List<String> requiredTypes) {
        this.requiredTypes = requiredTypes == null ? new ArrayList<String>() : requiredTypes;
    }
}
