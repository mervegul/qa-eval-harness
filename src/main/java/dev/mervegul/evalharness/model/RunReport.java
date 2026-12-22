package dev.mervegul.evalharness.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/** Everything one run produced. Written to runs/ so later runs can diff against it. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RunReport {

    private String runId;
    private String startedAt;
    private String model;
    private String judgeModel;
    private String dataset;
    private double passThreshold;
    private double coverageThreshold;
    private List<CaseResult> results = new ArrayList<>();

    public int total() {
        return results.size();
    }

    public int passedCount() {
        int n = 0;
        for (CaseResult r : results) {
            if (r.isPassed()) {
                n++;
            }
        }
        return n;
    }

    public double passRate() {
        if (results.isEmpty()) {
            return 0.0;
        }
        return (double) passedCount() / (double) results.size();
    }

    public double meanCoverageRecall() {
        if (results.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (CaseResult r : results) {
            sum += r.coverageRecall();
        }
        return sum / results.size();
    }

    public String getRunId() {
        return runId;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public String getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(String startedAt) {
        this.startedAt = startedAt;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getJudgeModel() {
        return judgeModel;
    }

    public void setJudgeModel(String judgeModel) {
        this.judgeModel = judgeModel;
    }

    public String getDataset() {
        return dataset;
    }

    public void setDataset(String dataset) {
        this.dataset = dataset;
    }

    public double getPassThreshold() {
        return passThreshold;
    }

    public void setPassThreshold(double passThreshold) {
        this.passThreshold = passThreshold;
    }

    public double getCoverageThreshold() {
        return coverageThreshold;
    }

    public void setCoverageThreshold(double coverageThreshold) {
        this.coverageThreshold = coverageThreshold;
    }

    public List<CaseResult> getResults() {
        return results;
    }

    public void setResults(List<CaseResult> results) {
        this.results = results;
    }
}
