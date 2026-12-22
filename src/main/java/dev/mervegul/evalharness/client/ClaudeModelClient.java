package dev.mervegul.evalharness.client;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import dev.mervegul.evalharness.model.EvalCase;
import dev.mervegul.evalharness.model.GeneratedTestPlan;

/**
 * Calls Claude and asks for a test plan back as structured JSON. The SDK derives the
 * schema from GeneratedTestPlan, so a malformed answer fails at the API rather than
 * halfway through our parsing.
 */
public class ClaudeModelClient implements ModelClient {

    private static final String SYSTEM_PROMPT =
            "You are a senior QA engineer writing test scenarios from a requirement.\n"
          + "Cover the happy path, the failures, the boundaries and anything a user could do wrong.\n"
          + "Every scenario gets a unique title, concrete steps and one expected result.\n"
          + "Use only these scenario types: positive, negative, boundary, security, integration.\n"
          + "Write steps a tester could follow without asking you a question.";

    private final AnthropicClient client;
    private final String model;
    private final long maxTokens;

    public ClaudeModelClient(AnthropicClient client, String model, long maxTokens) {
        this.client = client;
        this.model = model;
        this.maxTokens = maxTokens;
    }

    @Override
    public GeneratedTestPlan generatePlan(EvalCase evalCase) {
        String user = "Requirement:\n" + evalCase.getRequirement()
                + "\n\nProduce at least " + evalCase.getMinScenarios() + " scenarios.";

        StructuredMessageCreateParams<GeneratedTestPlan> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(maxTokens)
                .system(SYSTEM_PROMPT)
                .outputConfig(GeneratedTestPlan.class)
                .addUserMessage(user)
                .build();

        return client.messages().create(params).content().stream()
                .flatMap(block -> block.text().stream())
                .map(typed -> typed.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No structured content came back for case " + evalCase.getId()));
    }

    @Override
    public String name() {
        return model;
    }
}
