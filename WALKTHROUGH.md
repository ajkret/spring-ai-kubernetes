# Fin Radar — Hands-On Implementation Walkthrough

**Stack:** Java 25 · Spring Boot 4.2 · Spring AI 2.1 · PostgreSQL 17 (`pgvector`) · React + TypeScript · Kubernetes (Rancher Desktop + Traefik)  
**Target LLM:** Local Ollama (`qwen3.8:27b-mtp-q4_K_M` on RTX 4090), plus profile-switchable Google Gemini & Anthropic Claude

---

## Architecture Recap

```mermaid
flowchart LR
    UI["React Dashboard + Chat\nhttp://traefik.fin-radar.localdev.me"] -->|"/api/chat & SSE /api/stream/dashboard"| Backend["fin-radar-backend (:8080)\nSpring AI Agent + MCP Client + Worker"]
    Backend -->|"JPA + pgvector"| DB["PostgreSQL 17 (finradar)"]
    Backend -->|"Streamable HTTP /mcp"| MCP["mcp-market-server (:8081)\n@McpTool endpoints"]
    Backend -->|"LLM calls"| LLM["Ollama (RTX 4090) / Gemini / Claude"]
    MCP --> APIs["BrasilAPI · Frankfurter · CoinGecko"]
```

---

## Milestone 1: Build the MCP Server (`mcp-market-server/`)

Start with **one** free API — **BrasilAPI Taxas** — before adding the other three.

### 1.1 Enable Streamable HTTP Transport
In `mcp-market-server/src/main/resources/application.yml`, explicitly set `protocol: STREAMABLE` (Spring AI 2.1 defaults to legacy SSE if omitted):

```yaml
spring:
  ai:
    mcp:
      server:
        enabled: true
        protocol: STREAMABLE
        name: fin-radar-market-mcp
        version: 1.0.0
        type: SYNC
        instructions: "Provides live Brazilian macro rates, CNPJ lookups, ECB exchange rates, and crypto prices."
```

### 1.2 Implement Your First `@McpTool` Service
Next to `BrazilApisTools.java` (`com.dersommer.finradar.mcp.tools`):
1. Define a `RestClient` bean (pointing at `https://brasilapi.com.br/api`).
2. Define a Java `record` for the API response:
   ```java
   public record BrazilianRate(String nome, BigDecimal valor) {}
   ```
3. Create a `@Service` (e.g. `BrasilApiTools`) with Spring AI 2.1 annotations (`org.springframework.ai.mcp.annotation.McpTool` and `McpToolParam`):
   - `listBrazilianRates()` → `GET /taxas/v1` (returns SELIC, CDI, IPCA)
   - `getBrazilianRate(String name)` → `GET /taxas/v1/{name}`
   - Write clear, specific `description` strings — the LLM uses these descriptions to decide when to invoke the tool.

### 1.3 Verify the MCP Server Before Touching the Backend
- Run **MCP Market Server** in IntelliJ (`:8081`).
- Confirm the startup log no longer says `No tool methods found` and instead registers your tool(s).
- Test interactively without an LLM using the official MCP Inspector:
  ```powershell
  npx @modelcontextprotocol/inspector
  ```
  Connect via **Streamable HTTP** to `http://localhost:8081/mcp`, run `tools/list`, and invoke `getBrazilianRate("SELIC")`.
- Write unit tests for your HTTP client (using Spring's `RestClient` / `MockRestServiceServer`) so builds never rely on live internet access.

---

## Milestone 2: Connect the MCP Client & Live Ollama Chat (`backend/`)

### 2.1 Enable the MCP Client
In `backend/src/main/resources/application.yml`:
```yaml
spring:
  ai:
    mcp:
      client:
        enabled: true
        name: fin-radar-client
        version: 1.0.0
        request-timeout: 30s
        type: SYNC
        streamable-http:
          connections:
            market-data:
              url: ${MCP_MARKET_SERVER_URL:http://localhost:8081}
              endpoint: /mcp
```
And in `backend/src/main/resources/application-k8s.yml`:
```yaml
spring:
  ai:
    mcp:
      client:
        streamable-http:
          connections:
            market-data:
              url: http://mcp-market-server-svc.fin-radar.svc.cluster.local
              endpoint: /mcp
```
> **Startup order tip:** Start `mcp-market-server` before `fin-radar-backend` so the MCP client can discover tools during boot.

### 2.2 Wire MCP Tools Into `ChatClient`
In `backend/.../service/AgentService.java`:
- Inject `Optional<ToolCallbackProvider>` (auto-configured by `spring-ai-starter-mcp-client`).
- Pass it into `ChatClient.Builder` using `.defaultToolCallbacks(toolCallbackProvider)`.

### 2.3 Test Live Against Your RTX 4090 (Ollama)
- Keep Postgres reachable via `kubectl port-forward svc/postgres-svc 5432:5432 -n fin-radar`.
- Start **MCP Market Server**, **Backend (Ollama - Live)** (`APP_AGENT_STUB_MODE=false`), and **Frontend (Vite Dev)** in IntelliJ.
- Ask in the chat window:
  - *"What is the current SELIC rate?"*
  - *"What is the current IPCA index?"*
- Watch Qwen 3.8 27B invoke your Java MCP server and answer with live BrasilAPI data.

---

## Milestone 3: Remaining 3 APIs + Agent-Controlled Dashboard Panels

### 3.1 Add the Remaining 3 Public APIs to `mcp-market-server/`
1. **Frankfurter FX**: `https://api.frankfurter.app/latest?from=USD&to=BRL,EUR`
   - Tool: `getExchangeRate(String fromCurrency, String toCurrencies)`
2. **BrasilAPI CNPJ**: `https://brasilapi.com.br/api/cnpj/v1/{cnpj}`
   - Tool: `lookupCompanyByCnpj(String cnpj)` (strip punctuation before calling)
3. **CoinGecko Crypto**: `https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana&vs_currencies=usd,brl&include_24hr_change=true`
   - Tool: `getCryptoPrices(List<String> coinIds, String vsCurrency)` — **batch all coin IDs into one call** to stay safely under CoinGecko's ~10–30 req/min free limit.

### 3.2 Let the Agent Add & Remove Dashboard Panels
Create a local `@Service` (e.g. `DashboardTools`) in `backend/` with Spring AI `@Tool` methods delegating to `DashboardService`:
- `addDashboardPanel(symbol, displayName, category, sourceApi, unit)` → calls `dashboardService.addOrActivateInstrument(...)`
- `removeDashboardPanel(symbol)` → calls `dashboardService.removeInstrument(...)`
- `listDashboardPanels()` → calls `dashboardService.getActivePanels()`

Register it on `ChatClient` via `.defaultTools(dashboardTools)`. Now prompts like *"Create a panel for CDI"* and *"Add the BRL to USD conversion rate to the panel"* will update PostgreSQL and push new cards live onto the React dashboard over SSE!

---

## Milestone 4: 10-Minute Background Worker (`MarketPollingWorker`)

In `backend/.../worker/MarketPollingWorker.java`:
1. Inject `List<McpSyncClient>` (auto-configured by `spring-ai-starter-mcp-client`).
2. Every 10 minutes (`@Scheduled`, `600000` ms — keeping comfortably inside free API tiers):
   - Group active `TrackedInstrument` rows by `sourceApi` (`BRASIL_API`, `BRAPI`, `FRANKFURTER`, `COINGECKO`).
   - Call the corresponding MCP tool via `mcpSyncClient.callTool(...)` (1 batched call per API source).
   - Call `dashboardService.recordSnapshot(instrument, value, change24h)` for each result.
3. Because `DashboardService.recordSnapshot` broadcasts an SSE `panel-updated` event, the React sparklines and latest-10 reading lists update live every 10 minutes without refreshing the page.

> **Data freshness note:** CoinGecko moves every minute; Frankfurter updates once per business day (~16:00 CET); BrasilAPI macro rates update monthly / per COPOM cycle.

---

## Milestone 5: Spring AI Agent Harness + `pgvector` Long-Term Memory (RAG)

1. **Pull a fixed embedding model in Ollama**:
   ```powershell
   ollama pull nomic-embed-text
   ```
   Keep one consistent embedding model (`768` dimensions) even if you switch chat models (Ollama ↔ Gemini ↔ Claude), so the `pgvector` column dimension never conflicts.
2. **Enable `pgvector` schema initialization** in `backend/src/main/resources/application.yml`:
   ```yaml
   spring.ai.vectorstore.pgvector.initialize-schema: true
   ```
3. **Wire RAG & Session Memory**:
   - Inject `VectorStore` and attach `QuestionAnswerAdvisor` to your agent to store & retrieve past CNPJ dossiers, user watch preferences, or financial glossaries.
   - Explore `spring-ai-agent` (already in `backend/pom.xml`) for typed `Agent<I, O>` orchestration, tool-call limits, and durable session history.

---

## Quick Daily Commands (Rancher Desktop)

```powershell
# Single-command build & test (Java + React)
.\mvnw.cmd verify -Pfrontend -B

# Rebuild Docker images & roll out to Rancher Desktop
docker build -f backend/Dockerfile -t kretz71/fin-radar-backend:latest .
docker build -f mcp-market-server/Dockerfile -t kretz71/fin-radar-mcp-server:latest .
docker build -t kretz71/fin-radar-frontend:latest ./frontend
kubectl rollout restart deployment/fin-radar-backend deployment/mcp-market-server -n fin-radar

# Toggle live Ollama vs Stub mode in K8s without rebuilding
kubectl set env deployment/fin-radar-backend -n fin-radar APP_AGENT_STUB_MODE=false

# Postgres access (pod psql or port-forward for IntelliJ)
kubectl exec -it deploy/postgres-pgvector -n fin-radar -- psql -U postgres -d finradar
kubectl port-forward svc/postgres-svc 5432:5432 -n fin-radar
```
