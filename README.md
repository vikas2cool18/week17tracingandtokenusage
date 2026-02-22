# Week 17 — AI Observability: Distributed Tracing & Token Usage

This project demonstrates how to observe the **complete lifecycle of an AI request** using:
- **Distributed Tracing** with Zipkin (via Micrometer + OpenTelemetry)
- **Manual Token Usage Logging** for cost tracking

## Quick Start

### 1. Start Zipkin

```bash
docker compose up -d
```

Zipkin UI: [http://localhost:9411](http://localhost:9411)

### 2. Start the Application

```bash
./gradlew bootRun
```

### 3. Send a Request

```bash
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "Explain distributed tracing in 2 sentences"}'
```

Or via browser: [http://localhost:8080/api/chat?message=Hello](http://localhost:8080/api/chat?message=Hello)

### 4. View Traces in Zipkin

Open [http://localhost:9411](http://localhost:9411) → Click **Run Query** → Click on the trace to see the full span waterfall.

---

## Architecture

```
┌──────────┐      ┌────────────────────┐      ┌──────────┐      ┌────────┐
│  Client   │─────►│  ChatController    │─────►│  OpenAI  │      │ Zipkin │
│ (cURL/    │◄─────│  ObservabilityAi   │◄─────│   API    │      │   UI   │
│  Browser) │      │  Service           │      └──────────┘      └────────┘
└──────────┘      └────────┬───────────┘                            ▲
                           │                                        │
                           └── Trace spans exported via OTLP ──────┘
```

**What gets traced:**
- HTTP request to `/api/chat`
- Spring AI ChatClient call to OpenAI
- Token usage metadata (logged with Trace ID)

---

## What to Look For

### In Application Logs

```
INFO [week17tracingandtokenusage,abc123def456,span789] >>> AI Request initiated | prompt="..."
INFO [week17tracingandtokenusage,abc123def456,span789] │ TOKEN USAGE REPORT
INFO [week17tracingandtokenusage,abc123def456,span789] │ Prompt Tokens     : 42
INFO [week17tracingandtokenusage,abc123def456,span789] │ Completion Tokens : 128
INFO [week17tracingandtokenusage,abc123def456,span789] │ Total Tokens      : 170
INFO [week17tracingandtokenusage,abc123def456,span789] │ Est. Cost      : $0.000083
```

### In Zipkin UI

- Find the same **Trace ID** (`abc123def456`) in Zipkin
- See the full span waterfall: HTTP → AI Chat → OpenAI API call
- Each span shows timing, and the AI span includes model metadata

---

## Checklist for Mentees ✅

Use this checklist to verify your setup is working correctly:

- [ ] **Zipkin is running**: Open [http://localhost:9411](http://localhost:9411) — you see the Zipkin UI
- [ ] **Application starts**: `./gradlew bootRun` shows `Started Week17TracingAndTokenUsageApplication`
- [ ] **Logs show Trace ID**: Application logs contain `[week17tracingandtokenusage,<traceId>,<spanId>]`
- [ ] **Token usage is logged**: After a request, logs show the TOKEN USAGE REPORT with prompt/generation/total tokens
- [ ] **Trace appears in Zipkin**: Click "Run Query" in Zipkin and find the trace for your request
- [ ] **Trace ID matches**: The `traceId` in your application logs **matches** the Trace ID shown in Zipkin UI
- [ ] **Span waterfall visible**: Click the trace in Zipkin to see the span waterfall (HTTP → AI call)
- [ ] **Cost estimation logged**: The logs show estimated cost based on token usage

### Verification Steps

1. Send a request:
   ```bash
   curl "http://localhost:8080/api/chat?message=What+is+Spring+AI"
   ```

2. Note the **Trace ID** from the log line:
   ```
   INFO [week17tracingandtokenusage,6f3c2a1b4d5e6f7a,...]
                                     ^^^^^^^^^^^^^^^^
                                     This is the Trace ID
   ```

3. Go to Zipkin UI → Paste the Trace ID → Verify the spans match

---

## Key Configuration

| Property | Value | Purpose |
|----------|-------|---------|
| `management.tracing.sampling.probability` | `1.0` | Trace 100% of requests |
| `spring.ai.chat.observations.log-prompt` | `true` | Log AI prompts in traces |
| Zipkin endpoint | `http://localhost:9411/api/v2/spans` | Where traces are exported |
| Log pattern | `%5p [app,traceId,spanId]` | Include trace context in logs |

## Tech Stack

- Spring Boot 3.5.10
- Spring AI 1.1.2 (OpenAI gpt-4o-mini)
- Micrometer Tracing + OpenTelemetry Bridge
- Zipkin (Docker)
