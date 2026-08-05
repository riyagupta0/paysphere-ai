# AI

AI is an **assistive layer**. It never bypasses authorization, payment controls, approval
rules or human review, and it **degrades gracefully** when no model is available.

## Provider architecture

```mermaid
flowchart TD
    A[/api/v1/ai/*/] --> AUTH[Authorization + Tenant Filter]
    AUTH --> ORCH[AI Orchestrator]
    ORCH --> RET[Retrieval Layer<br/>tenant-scoped queries / optional pgvector]
    ORCH --> P1[GeminiProvider - free API]
    ORCH --> P2[OllamaProvider - local]
    ORCH --> P3[RuleBasedFallbackProvider]
    ORCH --> VAL[JSON schema / DTO validation]
    VAL --> AUDIT[(ai_interactions)]
```

`AIProvider` is an interface; the orchestrator selects a provider from configuration
(`AI_PROVIDER=ollama|gemini|fallback`) and falls back deterministically when the chosen
model is unavailable. **API keys live server-side only** — never in Angular.

## Features

| Feature | Input | Output | Human control |
|---|---|---|---|
| Vendor recommendation | RFQ + vendor history | ranked vendors + **reasons** + confidence | buyer selects |
| Procurement assistant | question + authorized data | answer + source records | user acts |
| Invoice extraction | PDF/image | structured invoice fields | finance verifies/edits |
| Summarization | RFQ/quotation/invoice/report | short summary + risks | user reviews |
| Anomaly detection | transaction features | risk score + reason codes | finance reviews (never auto-blocks) |

## Truthfulness & governance

- Every response is tagged with its **actual** provider — never claim model output when the
  rule-based fallback ran:
  ```json
  { "provider": "RULE_BASED_FALLBACK", "result": { } }
  { "provider": "OLLAMA", "model": "llama3.1", "result": { } }
  ```
- Prompts are **versioned**; machine-consumed responses use **structured JSON** validated
  against a Java DTO / schema before persistence.
- `ai_interactions` stores feature, provider, model, prompt version, latency, input hash and
  output — **no secrets**.
- Recommendations always show **reasons**, not just a score.

## Zero-cost strategy

Ollama (local) is the safe baseline; Gemini free tier is an optional cloud enhancement; the
rule-based provider guarantees demo-critical flows keep working with no quota. Python/FastAPI
is introduced only if custom ML/OCR is needed, and never mutates financial state.
