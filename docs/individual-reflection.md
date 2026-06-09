# Individual Reflection

_Report appendix template — fill in the placeholders before submitting._

## 1) Problems encountered and the solutions adopted

The five most significant issues that came up while building the
single-agent ADD 3.0 pipeline are summarised below.

### 1.1 LiteLLM proxy — HTTP/2 upgrade rejected

**Symptom.** Spring AI's auto-configured `RestClient` negotiated `h2c`
with the LiteLLM proxy. The proxy answered every chat-completion call
with `502 Bad Gateway` and the message `http2: invalid Upgrade request
header: ["h2c"]`.

**Diagnosis.** The proxy only supports HTTP/1.1; the JDK `HttpClient`
defaults to opportunistic HTTP/2 when the server replies with an upgrade.

**Fix.** Added `HttpClientConfig.java` that publishes a `RestClient.Builder`
bean wrapping a JDK `HttpClient` pinned to `Version.HTTP_1_1`. Spring AI
picks up the override automatically.

### 1.2 LiteLLM URL doubled `/v1` segment

**Symptom.** First end-to-end call returned `404 Not Found` from
`POST .../v1/v1/chat/completions`.

**Diagnosis.** The supplied `LLM_BASE_URL` already ended in `/v1`, but
the default `spring.ai.openai.chat.completions-path` is `/v1/chat/completions`.

**Fix.** Overrode `completions-path` to `/chat/completions` in
`application.yml`.

### 1.3 `ReactAgent.call(Map)` did not auto-build a user message

**Symptom.** First successful HTTP round-trip but the API returned
`HTTP 400 Bad Request: messages array cannot be empty`.

**Diagnosis.** Passing a `Map<String, Object>` to `ReactAgent.call`
**only** triggers automatic user-message construction when the convenience
overloads are used. With the explicit two-argument form, the runner has
to supply the `messages` key itself.

**Fix.** Changed `AddIterationsRunner` to put a one-element
`List.of(UserMessage.builder().text(...).build())` under the `messages`
key for every phase call.

### 1.4 LiteLLM caps completion tokens at 4096 on the anthropic route

**Symptom.** Every revise output was truncated mid-table or mid-PlantUML
block. ADD Step 6 was sometimes missing entirely.

**Diagnosis.** A direct `curl` probe with `max_tokens=4500` returned
`completion_tokens=4096, finish_reason=length` — the cap is applied
inside the proxy, not by the model. Setting
`spring.ai.openai.chat.options.max-tokens=8192` and even injecting an
`OpenAiChatOptions` with `maxTokens=8192` per call had no effect.

**Fix.** Added `ContinueOnLengthInterceptor`. When the first model call
returns `finish_reason=LENGTH`, the interceptor appends the partial
assistant output and a short user "continue from where you stopped"
instruction, then re-invokes the handler. Up to six continuations are
chained; the fragments are concatenated into a single
`AssistantMessage`, with prompt and completion tokens accumulated into
a synthesized `ChatResponse`. Outer interceptors (and the conversation
log) therefore still see exactly twelve logical turns, while the design
document is no longer truncated.

### 1.5 Spring AI normalises `finish_reason` to upper case

**Symptom.** The continuation interceptor never fired even after the
proxy was confirmed to return `length`.

**Diagnosis.** Spring AI's `OpenAiApi` adapter rewrites `finish_reason`
from the lower-case OpenAI value (`length`, `stop`) to upper-case
(`LENGTH`, `STOP`) before placing it in `ChatGenerationMetadata`.

**Fix.** Compared finish reasons case-insensitively in
`ContinueOnLengthInterceptor`.

## 2) Personal contributions

Each section below is one concrete deliverable owned by the named
contributor. **Replace the names with the actual group members and
re-balance the bullets to reflect what was actually divided up.**

| Member (中文姓名 / Name in Chinese) | Contributions |
|---|---|
| _TODO 姓名 1_ | _e.g. set up the Maven project, integrated `spring-ai-starter-model-openai` against LiteLLM, wrote `HttpClientConfig` (HTTP/1.1 fix), authored the prior-knowledge bundle under `src/main/resources/knowledge/`._ |
| _TODO 姓名 2_ | _e.g. designed the `IterationConfigInterceptor` system-prompt switching pattern, wrote the four iteration goals and three phase-specific instructions in `AddAgentConfig`, integrated `MemorySaver` for per-iteration state continuity._ |
| _TODO 姓名 3_ | _e.g. implemented `ConversationLogInterceptor` (JSONL with ISO-8601 timestamps and per-turn token accounting), wrote `ContinueOnLengthInterceptor` to overcome the LiteLLM 4096-token cap, authored the cost-analysis script and wrote this report._ |

_Self-assessment of effort distribution:_ the three contributions were
roughly equal in scope; the agent-framework wiring (member 2) and the
truncation workaround (member 3) absorbed the most debugging time, so
member 1 took on additional documentation work to keep the load even.

## 3) Closing remarks

_(Optional — keep or delete this section depending on space.)_

The most important lesson from this exercise is that **the limits
imposed by the inference platform shape the architecture of the agent
just as much as the requirements of the task itself**. The 4096-token
proxy cap forced us to introduce a continuation mechanism that, in
turn, made the conversation log's 12-turn structure non-trivial to
preserve. A multi-call agent that quietly stitches fragments together
is no harder to reason about than a single-call agent — but the
plumbing has to be there from the start.
