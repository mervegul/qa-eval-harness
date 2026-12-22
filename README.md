# qa-eval-harness

An evaluation harness for LLM-generated test plans.

The thing under test is a prompt: give a model a requirement, get back test scenarios.
The problem is that the output is different every time, so "did it work" is not a
question an assertion can answer on its own. This measures it instead.

Every run scores 26 requirements against a golden dataset, reports a pass rate and a
coverage figure, saves the run, and exits non-zero when the score falls below the gate.
That makes it something a pipeline can fail on.

## How it scores

Two layers, because one is not enough.

**Deterministic checks** run first and cost nothing. The model answers through a JSON
schema, so the shape is guaranteed before parsing. On top of that: enough scenarios,
every scenario has a title, steps and an expected result, no duplicate titles, no
invented scenario types, and the types the case demands are all present. A plan that
fails here is marked failed and never reaches the judge, which keeps the bill down.

**A judge model** runs second, on plans that are structurally sound. Each dataset case
lists the behaviours a competent plan has to exercise. The judge reads the plan and the
list and decides, one behaviour at a time, whether some scenario would actually catch a
defect in it. Keyword matching cannot do this; a scenario that repeats the words of a
requirement without testing it looks identical to one that does.

A case passes when the structural checks are clean and coverage recall is at or above
the per-case threshold.

The offline judge in `KeywordJudge` is the keyword baseline, kept on purpose. Run both
and the gap between them is the argument for paying for the model judge.

## Running it

Offline, no key, nothing billed:

```bash
mvn -q compile exec:java -Dexec.args="--stub"
```

Against the real model:

```bash
mvn -q compile exec:java -Dexec.args="--model claude-opus-5-5"
```

Credentials come from the environment. Either sign in with `ant auth login`, or set
`ANTHROPIC_API_KEY`.

### Options

| Flag | Default | What it does |
|---|---|---|
| `--dataset <path>` | `datasets/testcase-generation.json` | Which golden dataset to run |
| `--model <id>` | `claude-opus-5-5` | Model under test |
| `--judge-model <id>` | `claude-sonnet-5-5` | Model doing the grading |
| `--threshold <0-1>` | `0.8` | Pass-rate gate. Below it the process exits 1 |
| `--coverage-threshold <0-1>` | `0.8` | How much of a case has to be covered to pass |
| `--out <dir>` | `runs` | Where run files are written |
| `--baseline <file>` | | Diff this run against an earlier one |
| `--fail-on-regression` | | Exit 2 if a case that used to pass now fails |
| `--limit <n>` | | Only run the first n cases |
| `--stub` | | No API calls at all |
| `--stub-coverage <0-1>` | `0.8` | How good the offline stub pretends to be |

## Catching regressions

An overall score can improve while individual cases break. A prompt edit that lifts the
average and quietly kills two security cases is a bad change, and the headline number
hides it. So every run is saved and the next one can be diffed against it:

```bash
mvn -q compile exec:java -Dexec.args="--baseline runs/20261221-182402.json --fail-on-regression"
```

```
compared against 20261221-182402
  pass rate        38.5%  ->  61.5%
  coverage recall  66.3%  ->  78.1%
  broke  perm-001, audit-001
  fixed  api-004, data-001, report-001, report-002
```

That build fails on exit code 2 even though the pass rate went up.

## The dataset

`datasets/testcase-generation.json`, 26 requirements and 120 expected behaviours across
authentication, payments, API contracts, validation, permissions, search, uploads,
notifications, reporting, carts, audit logging and integration sync.

```json
{
  "id": "pay-001",
  "category": "payments",
  "requirement": "A customer pays with a saved card. The order is only created once the payment provider confirms the charge. A declined card leaves no order behind.",
  "minScenarios": 5,
  "requiredTypes": ["positive", "negative", "integration"],
  "mustCover": [
    "A successful charge creates exactly one order",
    "A declined card creates no order",
    "The customer is never charged twice for one checkout",
    "A timeout from the payment provider does not leave a half-created order",
    "The amount charged matches the order total including tax"
  ]
}
```

`requirement` is the only field the model under test ever sees. Everything else is the
answer key and stays out of the prompt.

To evaluate a different prompt or a different task, write a new dataset file in the same
shape and point `--dataset` at it.

## In CI

`.github/workflows/eval.yml` has two jobs. The first runs on every push with `--stub`,
so the harness is exercised for free and a broken runner is caught immediately. The
second runs on demand against the real model with the key in `ANTHROPIC_API_KEY`, fails
the build when the gate is missed, and uploads the run file as an artifact.

## Layout

```
datasets/              golden dataset
src/main/java/dev/mervegul/evalharness/
  EvalRunner.java      entry point, argument handling, the gate
  model/               dataset case, generated plan, judge verdicts, results
  client/              the model under test, and an offline stand-in
  judge/               the judge model, and a keyword baseline
  score/               deterministic checks
  report/              console output, run files, run-to-run diff
```

`ModelClient` and `Judge` are interfaces with an offline implementation each, so the
harness can be run and changed without a network call or a bill.

## Requirements

Java 11 and Maven.
