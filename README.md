# HPS ADD 3.0 Single-Agent (SE Architecture HW2)

A single-agent application that drives the **ADD 3.0** design process for the
**Hotel Pricing System** case study. Built on Spring AI Alibaba's `ReactAgent`,
following the *single agent, step-based configuration* pattern from
`examples/multiagent-patterns/handoffs-singleagent`.

## What it does

One `ReactAgent` is created at startup. A `ModelInterceptor` rewrites the
system prompt before every model call based on graph state:

- `current_iteration` ∈ {`iter1`, `iter2`, `iter3`, `iter4`}
- `current_phase`     ∈ {`draft`, `reflect`, `revise`}

The runner triggers four iterations × three phases (12 calls total). For each
iteration the agent first produces a draft (ADD Steps 2–6), then self-reflects
(ADD Step 7), then revises and re-emits the full iteration output.

Every model call is recorded as a JSONL line (with ISO-8601 timestamp,
iteration, phase, prompt/completion tokens, full input and output) under
`./logs/conversation-YYYYMMDD-HHmmss.jsonl`. This is the "complete
conversation log with timestamps" deliverable.

A cost summary (turns, total tokens, wall-clock minutes) is printed at the
end — these go directly into the report's interaction-cost-analysis table.

## Layout

```
hps-add3-agent/
├── pom.xml
├── README.md
└── src/main/
    ├── resources/
    │   ├── application.yml
    │   └── knowledge/                     # the only allowed prior knowledge
    │       ├── add3.md
    │       ├── hotel_pricing_system.md
    │       └── iteration_plan.md
    └── java/com/seda/hps/agent/
        ├── HpsAddAgentApplication.java
        ├── AddAgentConfig.java            # ReactAgent + iteration/phase prompts
        ├── runner/
        │   └── AddIterationsRunner.java   # 4 iterations × 3 phases
        └── support/
            ├── AddStateConstants.java
            ├── KnowledgeLoader.java
            ├── IterationConfigInterceptor.java   # per-call system prompt
            ├── ConversationLogInterceptor.java   # timestamped JSONL log
            └── AddAgentHook.java
```

## Running

LiteLLM is OpenAI-compatible, so the OpenAI Spring AI starter is used.

```shell
export LLM_BASE_URL=http://localhost:6655/litellm     # LiteLLM proxy root
export LLM_API_KEY=...                                # your key
export LLM_MODEL_ID=anthropic--claude-4.6-sonnet      # for dry-run; switch to the
                                                       # course-issued model on the
                                                       # actual assignment day

../spring-ai-alibaba/mvnw -f pom.xml package -DskipTests
java -jar target/hps-add3-agent-0.0.1-SNAPSHOT.jar
```

`add.run-iterations=true` is the default, so the four-iteration round runs on
startup. Set it to `false` to start the app without invoking the model (useful
for unit tests).

## Switching to the course-issued account

On assignment day the only changes needed are:

1. `export LLM_API_KEY=<the issued key>`
2. `export LLM_MODEL_ID=<gemini-3.1-pro-preview | gpt-5.4 | deepseek-v4-pro>`
   (using whatever LiteLLM route name maps to the chosen model).

No code changes.

## Hard rules respected

The system prompt and the role header enforce the assignment's hard rules:

- Only the three `knowledge/*.md` files are usable as prior knowledge.
- Every decision rule must trace back to a driver / concern / constraint.
- Views must be Mermaid or PlantUML.
- No few-shot examples or hand-written demonstration outputs.
- Iteration order is fixed; iterations may not be merged or skipped.
