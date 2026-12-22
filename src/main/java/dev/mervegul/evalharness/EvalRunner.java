package dev.mervegul.evalharness;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.mervegul.evalharness.client.ClaudeModelClient;
import dev.mervegul.evalharness.client.ModelClient;
import dev.mervegul.evalharness.client.StubModelClient;
import dev.mervegul.evalharness.judge.ClaudeJudge;
import dev.mervegul.evalharness.judge.Judge;
import dev.mervegul.evalharness.judge.KeywordJudge;
import dev.mervegul.evalharness.model.CaseResult;
import dev.mervegul.evalharness.model.CoverageVerdicts;
import dev.mervegul.evalharness.model.EvalCase;
import dev.mervegul.evalharness.model.GeneratedTestPlan;
import dev.mervegul.evalharness.model.RunReport;
import dev.mervegul.evalharness.report.ReportWriter;
import dev.mervegul.evalharness.report.RunComparator;
import dev.mervegul.evalharness.score.DeterministicChecks;

import java.io.File;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs the golden dataset through a model, scores what comes back, and fails the
 * build when the score drops below the gate.
 *
 * Exit codes: 0 fine, 1 below the pass-rate gate, 2 a case that used to pass now fails.
 */
public final class EvalRunner {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final DateTimeFormatter RUN_ID =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    public static void main(String[] args) throws Exception {
        Map<String, String> opts = parseArgs(args);

        if (opts.containsKey("help")) {
            printUsage();
            return;
        }

        String datasetPath = opts.getOrDefault("dataset", "datasets/testcase-generation.json");
        String model = opts.getOrDefault("model", "claude-opus-5-5");
        String judgeModel = opts.getOrDefault("judge-model", "claude-sonnet-5-5");
        double passThreshold = Double.parseDouble(opts.getOrDefault("threshold", "0.8"));
        double coverageThreshold = Double.parseDouble(opts.getOrDefault("coverage-threshold", "0.8"));
        File outDir = new File(opts.getOrDefault("out", "runs"));
        boolean stub = opts.containsKey("stub");
        boolean failOnRegression = opts.containsKey("fail-on-regression");
        int limit = Integer.parseInt(opts.getOrDefault("limit", "0"));

        List<EvalCase> cases = MAPPER.readValue(
                new File(datasetPath), new TypeReference<List<EvalCase>>() { });
        if (limit > 0 && limit < cases.size()) {
            cases = cases.subList(0, limit);
        }

        ModelClient modelClient;
        Judge judge;
        if (stub) {
            modelClient = new StubModelClient(
                    Double.parseDouble(opts.getOrDefault("stub-coverage", "0.8")));
            judge = new KeywordJudge();
        } else {
            AnthropicClient client = AnthropicOkHttpClient.fromEnv();
            modelClient = new ClaudeModelClient(client, model, 16000L);
            judge = new ClaudeJudge(client, judgeModel, 8000L);
        }

        RunReport report = new RunReport();
        report.setRunId(ZonedDateTime.now(ZoneOffset.UTC).format(RUN_ID));
        report.setStartedAt(ZonedDateTime.now(ZoneOffset.UTC).toString());
        report.setModel(modelClient.name());
        report.setJudgeModel(judge.name());
        report.setDataset(datasetPath);
        report.setPassThreshold(passThreshold);
        report.setCoverageThreshold(coverageThreshold);

        for (EvalCase evalCase : cases) {
            System.out.print("running " + evalCase.getId() + " ... ");
            CaseResult result = runCase(evalCase, modelClient, judge, coverageThreshold);
            report.getResults().add(result);
            System.out.println(result.getError() != null
                    ? "error"
                    : (result.isPassed() ? "pass" : "fail"));
        }

        ReportWriter.printConsole(report);
        File saved = ReportWriter.writeJson(report, outDir);
        System.out.println("saved            " + saved.getPath());

        int exit = 0;

        if (opts.containsKey("baseline")) {
            RunReport baseline = ReportWriter.readJson(new File(opts.get("baseline")));
            RunComparator.printDiff(baseline, report);
            if (failOnRegression && RunComparator.hasRegressions(baseline, report)) {
                System.out.println();
                System.out.println("FAILED: a case that used to pass now fails");
                exit = 2;
            }
        }

        if (report.passRate() < passThreshold) {
            System.out.println();
            System.out.printf("FAILED: pass rate %.1f%% is below the gate of %.1f%%%n",
                    report.passRate() * 100.0, passThreshold * 100.0);
            exit = exit == 0 ? 1 : exit;
        }

        System.exit(exit);
    }

    private static CaseResult runCase(EvalCase evalCase, ModelClient modelClient,
                                      Judge judge, double coverageThreshold) {
        CaseResult result = new CaseResult();
        result.setId(evalCase.getId());
        result.setCategory(evalCase.getCategory());
        result.setExpectedBehaviors(evalCase.getMustCover().size());

        long start = System.currentTimeMillis();
        try {
            GeneratedTestPlan plan = modelClient.generatePlan(evalCase);
            result.setScenarioCount(plan.getScenarios().size());

            List<String> structural = DeterministicChecks.run(evalCase, plan);
            result.setStructuralFailures(structural);

            // No point paying for a judge call on a plan that is already malformed.
            if (!structural.isEmpty()) {
                result.setPassed(false);
                result.setUncovered(new ArrayList<>(evalCase.getMustCover()));
                return result;
            }

            CoverageVerdicts verdicts = judge.judge(evalCase, plan);
            List<String> uncovered = new ArrayList<>();
            int covered = 0;
            for (CoverageVerdicts.Verdict v : verdicts.getVerdicts()) {
                if (v.isCovered()) {
                    covered++;
                } else {
                    uncovered.add(v.getExpectedBehavior());
                }
            }
            result.setCoveredBehaviors(covered);
            result.setUncovered(uncovered);
            result.setPassed(result.coverageRecall() >= coverageThreshold);
        } catch (RuntimeException e) {
            result.setError(e.getClass().getSimpleName() + ": " + e.getMessage());
            result.setPassed(false);
        } finally {
            result.setLatencyMs(System.currentTimeMillis() - start);
        }
        return result;
    }

    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> opts = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if (!a.startsWith("--")) {
                continue;
            }
            String key = a.substring(2);
            if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                opts.put(key, args[++i]);
            } else {
                opts.put(key, "true");
            }
        }
        return opts;
    }

    private static void printUsage() {
        System.out.println("qa-eval-harness");
        System.out.println();
        System.out.println("  --dataset <path>              golden dataset, default datasets/testcase-generation.json");
        System.out.println("  --model <id>                  model under test, default claude-opus-5-5");
        System.out.println("  --judge-model <id>            judge model, default claude-sonnet-5-5");
        System.out.println("  --threshold <0-1>             overall pass-rate gate, default 0.8");
        System.out.println("  --coverage-threshold <0-1>    per-case coverage needed to pass, default 0.8");
        System.out.println("  --out <dir>                   where run files go, default runs");
        System.out.println("  --baseline <file>             diff this run against an earlier one");
        System.out.println("  --fail-on-regression          exit 2 if a passing case starts failing");
        System.out.println("  --limit <n>                   only run the first n cases");
        System.out.println("  --stub                        no API calls, for checking the pipeline");
        System.out.println("  --stub-coverage <0-1>         how much the stub covers, for trying the diff");
    }

    private EvalRunner() {
    }
}
