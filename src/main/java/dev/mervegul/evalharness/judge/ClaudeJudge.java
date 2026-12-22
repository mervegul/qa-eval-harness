package dev.mervegul.evalharness.judge;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import dev.mervegul.evalharness.model.CoverageVerdicts;
import dev.mervegul.evalharness.model.EvalCase;
import dev.mervegul.evalharness.model.GeneratedTestPlan;

/**
 * One judge call per case rather than one per expected behaviour. Same verdicts,
 * a fraction of the tokens.
 */
public class ClaudeJudge implements Judge {

    private static final String SYSTEM_PROMPT =
            "You check test coverage. You are given a list of expected behaviours and a test plan.\n"
          + "For each expected behaviour, decide whether some scenario in the plan actually exercises it.\n"
          + "A scenario counts only if running it would catch a defect in that behaviour.\n"
          + "A scenario that merely mentions the same words does not count.\n"
          + "Return one verdict per expected behaviour, in the order given, and copy each one verbatim.";

    private final AnthropicClient client;
    private final String model;
    private final long maxTokens;

    public ClaudeJudge(AnthropicClient client, String model, long maxTokens) {
        this.client = client;
        this.model = model;
        this.maxTokens = maxTokens;
    }

    @Override
    public CoverageVerdicts judge(EvalCase evalCase, GeneratedTestPlan plan) {
        StringBuilder sb = new StringBuilder();
        sb.append("Requirement:\n").append(evalCase.getRequirement()).append("\n\n");
        sb.append("Expected behaviours:\n");
        for (String b : evalCase.getMustCover()) {
            sb.append("- ").append(b).append('\n');
        }
        sb.append("\nTest plan:\n");
        for (GeneratedTestPlan.GeneratedScenario s : plan.getScenarios()) {
            sb.append("- [").append(s.getType()).append("] ").append(s.getTitle()).append('\n');
            for (String step : s.getSteps()) {
                sb.append("    step: ").append(step).append('\n');
            }
            sb.append("    expected: ").append(s.getExpectedResult()).append('\n');
        }

        StructuredMessageCreateParams<CoverageVerdicts> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(maxTokens)
                .system(SYSTEM_PROMPT)
                .outputConfig(CoverageVerdicts.class)
                .addUserMessage(sb.toString())
                .build();

        return client.messages().create(params).content().stream()
                .flatMap(block -> block.text().stream())
                .map(typed -> typed.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Judge returned nothing for case " + evalCase.getId()));
    }

    @Override
    public String name() {
        return model;
    }
}
