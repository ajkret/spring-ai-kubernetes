# Fin Radar — Beginner's Guide to Building & Running

Welcome! **Fin Radar** is a full-stack Spring AI learning project combining:

- **Backend (`backend/`)**: Pure **Java 25**, **Spring Boot 4.2**, and **Spring AI 2.1** (AI Agent, REST API, live SSE push stream, 10-minute background worker, PostgreSQL + `pgvector`).
- **MCP Server Skeleton (`mcp-market-server/`)**: A separate **Java 25 / Spring Boot 4.2** app where you implement MCP tools for free-tier public market APIs (BrasilAPI, brapi.dev, Frankfurter, CoinGecko).
- **Frontend (`frontend/`)**: A minimal **React + TypeScript** single-page app with just two panes — live market cards on the left and an AI Agent chat on the right.
- **Kubernetes (`kubernetes/`)**: Ready-to-apply manifests for the `fin-radar` namespace using **Traefik** ingress and **PostgreSQL 17 with `pgvector`**.

> **Note for learners:** The MCP server tools, MCP client wiring, and `pgvector` RAG are **intentionally left as TODOs** so you can implement and test them yourself. Out of the box, the backend runs in **stub mode** (`APP_AGENT_STUB_MODE=true`) so you can verify the UI, chat, database, and live SSE dashboard right away.

---

## How Everything Connects

```mermaid
flowchart LR
    Browser["Browser (React App)"] -->|"http://traefik.fin-radar.localdev.me"| Traefik["Traefik Ingress"]
    Traefik -->|"/"| Frontend["Frontend (Nginx + React)"]
    Traefik -->|"/api/*"| Backend["Backend (Spring Boot + Spring AI)"]
    Backend -->|"SQL + pgvector"| Postgres["PostgreSQL 17 (finradar)"]
    Backend -.->|"MCP (TODO)"| McpServer["mcp-market-server"]
    Backend -.->|"LLM (default)"| Ollama["Ollama (Local GPU)"]
    Backend -.->|"LLM (optional)"| Cloud["Gemini / Claude"]
```

---

## 1. Prerequisites (Check Your Machine First)

Open a terminal (PowerShell on Windows, or bash/zsh on macOS/Linux) and check that these tools respond:

```powershell
java -version      # Needs Java 25
node -v            # Needs Node.js 20+
docker --version   # Provided by Rancher Desktop or Docker Desktop
kubectl version --client
```

> **Good news about Maven:** You do **not** need Maven installed globally. The repository root has a single parent [`pom.xml`](pom.xml) and **Maven Wrapper** (`.\mvnw.cmd` on Windows, `./mvnw` on Linux/macOS) that builds and tests both Java modules together.

---

## Opening in IntelliJ IDEA Ultimate

1. Open the **root folder** (`spring-ai-kubernetes/`) directly in IntelliJ Ultimate.
2. IntelliJ automatically detects the root `pom.xml` and loads both **`fin-radar-backend`** and **`mcp-market-server`** as Maven modules, plus **`frontend/`** (TypeScript/React) and **`kubernetes/`** (YAML) in the same window.
3. Pre-configured Run/Debug targets are already included in `.run/`:
   - **Backend (Ollama - Stub)** — starts on `:8080` with stub responses enabled
   - **Backend (Ollama - Live)** — starts on `:8080` calling your real Ollama model
   - **MCP Market Server** — starts on `:8081`
   - **Frontend (Vite Dev)** — starts on `:5173`

---

## 2. Building & Testing Everything in One Command

From the **repository root** (`spring-ai-kubernetes/`):

```powershell
# Build & test both Java apps (backend + mcp-market-server)
.\mvnw.cmd test -B
# On macOS/Linux: ./mvnw test -B

# Build & test BOTH Java apps + build the React frontend in a single command
.\mvnw.cmd verify -Pfrontend -B
```

You can also target a single module if needed:

```powershell
.\mvnw.cmd -pl backend test -B
.\mvnw.cmd -pl mcp-market-server test -B
```

If that passes, pick **one** of the four ways below to run the stack:
- **Option A — Local Dev** (fastest for writing code and debugging)
- **Option B — Plain Docker** (no Kubernetes needed)
- **Option C — Kubernetes with Rancher Desktop**
- **Option D — Kubernetes with k3d**

---

## Option A: Run Locally (Best for Coding & Debugging)

When developing day-to-day, run Postgres in Docker and run the Java & React apps directly on your machine (or from IntelliJ) for instant reloads and easy debugging.

### Step 1: Start PostgreSQL with `pgvector` in Docker
```powershell
docker run -d `
  --name fin-radar-postgres `
  -e POSTGRES_USER=postgres `
  -e POSTGRES_PASSWORD=PASSWORD `
  -e POSTGRES_DB=finradar `
  -p 5432:5432 `
  pgvector/pgvector:pg17
```

*(Wait ~5 seconds for Postgres to finish starting. Flyway automatically enables the `vector` extension and creates the tables when the backend boots.)*

### Step 2: Start the Backend (Terminal 1, from repo root)
```powershell
.\mvnw.cmd -pl backend spring-boot:run
```
Wait until you see `Started FinRadarBackendApplication`. It listens on **http://localhost:8080**.

### Step 3: Start the MCP Server Skeleton (Terminal 2 — Optional for now)
```powershell
.\mvnw.cmd -pl mcp-market-server spring-boot:run
```
It listens on **http://localhost:8081**.

### Step 4: Start the React Frontend (Terminal 3)
```powershell
cd frontend
npm install
npm run dev
```
Open **http://localhost:5173** in your browser!
*(Vite automatically forwards `/api/*` requests to `http://localhost:8080/*`, so there are no CORS headaches.)*

### Cleanup (Local Dev)
Press `Ctrl+C` in each terminal, then remove the Postgres container when done:
```powershell
docker rm -f fin-radar-postgres
```

---

## Option B: Build & Run Everything with Docker (No Kubernetes)

Want to test the real production containers without spinning up Kubernetes? Use a shared Docker network.

### Step 1: Build the 3 Docker Images
From the **repository root** (`spring-ai-kubernetes/`) — note `-f` and `.` for the Java apps so Docker can read the root parent `pom.xml`:

```powershell
docker build -f backend/Dockerfile -t kretz71/fin-radar-backend:latest .
docker build -f mcp-market-server/Dockerfile -t kretz71/fin-radar-mcp-server:latest .
docker build -f rag-ingestor/Dockerfile -t kretz71/fin-radar-rag-ingestor:latest .
docker build -t kretz71/fin-radar-frontend:latest ./frontend
```

### Step 2: Create a Docker Network & Start the Containers
```powershell
# 1. Create a bridge network so containers can talk to each other by name
docker network create fin-radar-net

# 2. Start PostgreSQL + pgvector
docker run -d --name postgres-svc --network fin-radar-net `
  -e POSTGRES_USER=postgres `
  -e POSTGRES_PASSWORD=PASSWORD `
  -e POSTGRES_DB=finradar `
  pgvector/pgvector:pg17

# 3. Start the MCP Server skeleton (optional)
docker run -d --name mcp-market-server-svc --network fin-radar-net `
  kretz71/fin-radar-mcp-server:latest

# 4. Start the Backend (connected to postgres-svc)
docker run -d --name fin-radar-backend --network fin-radar-net `
  -p 8080:8080 `
  -e SPRING_PROFILES_ACTIVE=ollama `
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres-svc:5432/finradar `
  -e SPRING_DATASOURCE_USERNAME=postgres `
  -e SPRING_DATASOURCE_PASSWORD=PASSWORD `
  -e OLLAMA_BASE_URL=http://host.docker.internal:11434 `
  -e APP_AGENT_STUB_MODE=true `
  kretz71/fin-radar-backend:latest

# 5. Start the Frontend (serves static files on port 8088)
docker run -d --name fin-radar-frontend --network fin-radar-net `
  -p 8088:80 `
  kretz71/fin-radar-frontend:latest
```

> **Note:** In plain Docker without Traefik, Nginx only serves the static React app on `http://localhost:8088` while the API is on `http://localhost:8080`. To test `/api/*` routing seamlessly through a single URL, use **Option A** (Vite proxy) or **Option C / D** (Kubernetes + Traefik).

### Check Logs & Cleanup (Docker)
```powershell
docker logs -f fin-radar-backend

# Stop and remove everything
docker rm -f fin-radar-frontend fin-radar-backend mcp-market-server-svc postgres-svc
docker network rm fin-radar-net
```

---

## Option C: Deploy to Kubernetes with Rancher Desktop

Make sure **Rancher Desktop** is running with:
- **Kubernetes**: Enabled
- **Container Engine**: `dockerd (moby)`
- **Traefik**: Enabled (default in Rancher Desktop)

### Step 1: Verify `kubectl` Points to Rancher Desktop
```powershell
kubectl config current-context
# Expected: rancher-desktop
```

### Step 2: Build the Local Docker Images
Rancher Desktop's `dockerd` shares images directly with its local Kubernetes cluster (`imagePullPolicy: IfNotPresent`), so you do **not** need to push to Docker Hub! Build from the **repository root**:

```powershell
docker build -f backend/Dockerfile -t kretz71/fin-radar-backend:latest .
docker build -f mcp-market-server/Dockerfile -t kretz71/fin-radar-mcp-server:latest .
docker build -f rag-ingestor/Dockerfile -t kretz71/fin-radar-rag-ingestor:latest .
docker build -t kretz71/fin-radar-frontend:latest ./frontend
```

### Step 3: Deploy Database & Secrets First
```powershell
kubectl apply -f kubernetes/namespace.yaml
kubectl apply -f kubernetes/db-secret.yaml
kubectl apply -f kubernetes/ai-secret.yaml
kubectl create secret generic market-api-secret -n fin-radar --from-literal=BRAPI_API_TOKEN='your-token-here' --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f kubernetes/tls-secret.yaml
kubectl apply -f kubernetes/postgres-volume.yaml
kubectl apply -f kubernetes/postgres.yaml

# Wait until PostgreSQL is Ready
kubectl wait -n fin-radar --for=condition=ready pod -l app=postgres-pgvector --timeout=120s
```

### Step 4: Deploy the Apps & Traefik Ingress
```powershell
kubectl apply -f kubernetes/mcp-market-server.yaml
kubectl apply -f kubernetes/backend.yaml
kubectl apply -f kubernetes/frontend.yaml
kubectl apply -f kubernetes/rag-ingestor-cronjob.yaml
kubectl apply -f kubernetes/traefik-ingress.yaml
```

### Step 5: Verify Pods & Open the App
```powershell
kubectl get pods -n fin-radar
```

Wait until every pod shows `1/1 Running`, then open:
👉 **http://traefik.fin-radar.localdev.me**

*(Why does `*.localdev.me` work without editing `/etc/hosts`? Public DNS for `localdev.me` always resolves every subdomain straight to `127.0.0.1`!)*

---

## Option D: Deploy to Kubernetes with `k3d`

If you use [**k3d**](https://k3d.io/) (lightweight k3s inside Docker) instead of Rancher Desktop, create a cluster with port `80`/`443` mapped and import your local images into it.

### Step 1: Create a `k3d` Cluster (Traefik is Included by Default)
```powershell
k3d cluster create fin-radar `
  --port "80:80@loadbalancer" `
  --port "443:443@loadbalancer"
```

Verify `kubectl` switched to your new cluster:
```powershell
kubectl config current-context
# Expected: k3d-fin-radar
```

### Step 2: Build & Import Your Local Docker Images into `k3d`
Unlike Rancher Desktop, `k3d` runs Kubernetes inside a Docker container, so you must copy your local images into the `k3d` cluster:

```powershell
# 1. Build images locally (from repo root)
docker build -f backend/Dockerfile -t kretz71/fin-radar-backend:latest .
docker build -f mcp-market-server/Dockerfile -t kretz71/fin-radar-mcp-server:latest .
docker build -f rag-ingestor/Dockerfile -t kretz71/fin-radar-rag-ingestor:latest .
docker build -t kretz71/fin-radar-frontend:latest ./frontend

# 2. Import images into the k3d cluster
k3d image import `
  kretz71/fin-radar-backend:latest `
  kretz71/fin-radar-mcp-server:latest `
  kretz71/fin-radar-frontend:latest `
  -c fin-radar
```

> **Tip:** Every time you rebuild a Docker image while developing on `k3d`, re-run `k3d image import ... -c fin-radar` and restart the deployment with `kubectl rollout restart deployment/fin-radar-backend -n fin-radar`.

### Step 3: Apply the Kubernetes Manifests
```powershell
kubectl apply -f kubernetes/namespace.yaml
kubectl apply -f kubernetes/db-secret.yaml
kubectl apply -f kubernetes/ai-secret.yaml
kubectl create secret generic market-api-secret -n fin-radar --from-literal=BRAPI_API_TOKEN='your-token-here' --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f kubernetes/tls-secret.yaml
kubectl apply -f kubernetes/postgres-volume.yaml
kubectl apply -f kubernetes/postgres.yaml

kubectl wait -n fin-radar --for=condition=ready pod -l app=postgres-pgvector --timeout=120s

kubectl apply -f kubernetes/mcp-market-server.yaml
kubectl apply -f kubernetes/backend.yaml
kubectl apply -f kubernetes/frontend.yaml
kubectl apply -f kubernetes/rag-ingestor-cronjob.yaml
kubectl apply -f kubernetes/traefik-ingress.yaml
```

> **Ollama Hostname Note for `k3d`:** In [kubernetes/backend.yaml](kubernetes/backend.yaml), `OLLAMA_BASE_URL` defaults to `http://host.rancher-desktop.internal:11434`. On `k3d`, the host machine is reachable via **`http://host.k3d.internal:11434`**.

### Step 4: Open the App & Cleanup (`k3d`)
Open 👉 **http://traefik.fin-radar.localdev.me**

To delete the entire `k3d` cluster when finished:
```powershell
k3d cluster delete fin-radar
```

---

## 3. Working with Kubernetes & PostgreSQL (Daily Cheat Sheet)

### Set `fin-radar` as Your Default Namespace
Run this once so you don't have to type `-n fin-radar` on every `kubectl` command:
```powershell
kubectl config set-context --current --namespace=fin-radar

# Verify your current default namespace
kubectl config view --minify --output 'jsonpath={..namespace}'
```
*(To switch back later: `kubectl config set-context --current --namespace=default`.)*

### Connect Directly to PostgreSQL Inside the Pod (`psql`)
No local PostgreSQL client required:
```powershell
kubectl exec -it deploy/postgres-pgvector -n fin-radar -- psql -U postgres -d finradar
```
Handy commands inside `psql`:
- `\dx` — confirm the `vector` (`pgvector`) extension is installed
- `\dt` — list tables (`tracked_instrument`, `rate_snapshot`, `flyway_schema_history`)
- `SELECT * FROM tracked_instrument;` — view tracked instruments
- `SELECT * FROM rate_snapshot ORDER BY recorded_at DESC LIMIT 10;` — inspect recent snapshots
- `\q` — exit `psql`

### Port-Forward PostgreSQL to `localhost:5432`
Use this to connect **IntelliJ Ultimate's Database tool**, **DBeaver**, **pgAdmin**, or to run/debug `backend` locally in IntelliJ against the Kubernetes database:
```powershell
kubectl port-forward svc/postgres-svc 5432:5432 -n fin-radar
```
Keep that terminal open and connect with:
- **Host**: `localhost`
- **Port**: `5432`
- **Database**: `finradar`
- **User**: `postgres`
- **Password**: `PASSWORD` (see [kubernetes/db-secret.yaml](kubernetes/db-secret.yaml))

### Market API Secret (`brapi.dev` Free-Tier Token)

For Brazilian B3 stock quotes (`brapi.dev`), four tickers (`PETR4`, `VALE3`, `MGLU3`, `ITUB4`) work with **no token**. To query all other B3 tickers on the **free tier** (paired with our 10-minute polling interval so we stay safely within free-tier rate limits):

1. **Get your free token**:
   - Create a free account at **[https://brapi.dev](https://brapi.dev)**.
   - Open the **Dashboard** (`https://brapi.dev/dashboard`) and copy your personal API token.
2. **Set (or update) the Secret directly in Kubernetes** (never commit your real token to git):
   ```powershell
   kubectl create secret generic market-api-secret -n fin-radar --from-literal=BRAPI_API_TOKEN='your-token-here' --dry-run=client -o yaml | kubectl apply -f -

   # Restart mcp-market-server if it was already running so it picks up the new env var
   kubectl rollout restart deployment/mcp-market-server -n fin-radar
   ```
3. **Verify safely** (shows key name & byte size without printing the secret value):
   ```powershell
   kubectl describe secret market-api-secret -n fin-radar
   ```
4. **For local IntelliJ runs**: open **Edit Configurations → MCP Market Server → Environment variables** and add `BRAPI_API_TOKEN=your-token-here` (or set `$env:BRAPI_API_TOKEN="your-token-here"` in PowerShell before running `.\mvnw.cmd -pl mcp-market-server spring-boot:run`).

### RAG PDF Ingestion (`CronJob`)
PDFs placed in an external folder on your machine (default: `D:\kubernetes\fin-radar\pdfs`, mounted read-only at `/data/pdfs` inside the pod) are embedded daily at `02:00 UTC` via `bge-m3` into `pgvector`.

#### Changing the External PDF Directory (For Other Machines / OSes)
You do **not** need to rebuild any Docker image or change `RAG_PDF_PATTERN` (`file:/data/pdfs/*.pdf`) inside Kubernetes—just point `hostPath.path` in [kubernetes/rag-ingestor-cronjob.yaml](kubernetes/rag-ingestor-cronjob.yaml) to your folder and re-apply:

| Environment | Example Local Folder | Value for `hostPath.path` |
| :--- | :--- | :--- |
| **Windows (Rancher Desktop / WSL2)** | `C:\fin-radar\pdfs` or `D:\kubernetes\fin-radar\pdfs` | `/mnt/c/fin-radar/pdfs` or `/mnt/d/kubernetes/fin-radar/pdfs` |
| **macOS** | `/Users/<you>/fin-radar/pdfs` | `/Users/<you>/fin-radar/pdfs` |
| **Linux** | `/home/<you>/fin-radar/pdfs` | `/home/<you>/fin-radar/pdfs` |
| **`k3d`** | Pass `--volume "<local-dir>:/data/pdfs@all"` on `k3d cluster create` | `/data/pdfs` |
| **Local IntelliJ / CLI run** | Any folder on your machine | Set env var `RAG_PDF_PATTERN=file:C:/fin-radar/pdfs/*.pdf` (or update `.run/RAG Ingestor (Local).run.xml`) |

After editing `kubernetes/rag-ingestor-cronjob.yaml`, re-apply it:
```powershell
kubectl apply -f kubernetes/rag-ingestor-cronjob.yaml
```

#### Running & Verifying Ingestion
1. **Copy your PDF(s) into the external folder** (and ensure `ollama pull bge-m3` is pulled):
   ```powershell
   New-Item -ItemType Directory -Force -Path D:\kubernetes\fin-radar\pdfs | Out-Null
   Copy-Item backend\src\main\resources\docs\BrDev.API-Restrictions.pdf D:\kubernetes\fin-radar\pdfs\
   ```
2. **Trigger the ingestion job manually anytime** (no waiting for the cron schedule):
   ```powershell
   kubectl create job --from=cronjob/fin-radar-rag-ingestor rag-manual-1 -n fin-radar
   kubectl logs -f job/rag-manual-1 -n fin-radar
   ```
3. **Verify chunks stored in `pgvector`**:
   ```powershell
   kubectl exec -it deploy/postgres-pgvector -n fin-radar -- psql -U postgres -d finradar -c "SELECT count(*), metadata->>'source' AS source FROM vector_store GROUP BY 2;"
   ```

---

## 4. Verifying Everything Works

Once the UI opens (either `http://localhost:5173` locally or `http://traefik.fin-radar.localdev.me` in Kubernetes):

1. Check the top-right badge on the dashboard — it should show a green **`Live SSE`** dot.
2. You should see two starter cards (**SELIC** and **IPCA**).
3. Click the three quick-validation chips in the **Agent Chat** pane on the right:
   - `"What is the current IPCA index"` → returns the stub response reminding you which BrasilAPI tool to wire.
   - `"What is the current SELIC rate"` → returns the stub response for SELIC.
   - `"Add the BRL to USD conversion rate to the panel"` → inserts a new row into PostgreSQL and **immediately pushes a new card onto your dashboard via SSE without refreshing the page!**

---

## 5. Connecting Real AI Models (Ollama, Gemini, Claude)

By default, `APP_AGENT_STUB_MODE=true` so you can test the stack without any LLM running. When you're ready to talk to a real model, set `APP_AGENT_STUB_MODE=false`.

### Local Ollama (Free, Runs on Your GPU)
1. Pull a tool-calling chat model and an embedding model (for `pgvector` later):
   ```powershell
   ollama pull qwen3.8:27b-mtp-q4_K_M
   ollama pull nomic-embed-text
   ```
2. **If running Backend inside Kubernetes (Rancher Desktop or k3d):**
   Set the environment variable `OLLAMA_HOST=0.0.0.0:11434` on your host OS and restart Ollama so containers can reach it across the VM boundary:
   ```powershell
   [System.Environment]::SetEnvironmentVariable("OLLAMA_HOST", "0.0.0.0:11434", "User")
   ```
3. Run locally (from repo root):
   ```powershell
   $env:APP_AGENT_STUB_MODE="false"
   .\mvnw.cmd -pl backend spring-boot:run "-Dspring-boot.run.profiles=ollama"
   ```
   Or toggle it live in Kubernetes without rebuilding:
   ```powershell
   kubectl set env deployment/fin-radar-backend -n fin-radar APP_AGENT_STUB_MODE=false
   ```

### Google GenAI / Gemini (Free Tier via AI Studio Key)
```powershell
$env:APP_AGENT_STUB_MODE="false"
$env:GEMINI_API_KEY="your-gemini-api-key"
.\mvnw.cmd -pl backend spring-boot:run "-Dspring-boot.run.profiles=google"
```

### Anthropic Claude (Requires Paid API Key)
```powershell
$env:APP_AGENT_STUB_MODE="false"
$env:ANTHROPIC_API_KEY="your-anthropic-api-key"
.\mvnw.cmd -pl backend spring-boot:run "-Dspring-boot.run.profiles=anthropic"
```

*(In Kubernetes, store keys in `ai-secret` and update `SPRING_PROFILES_ACTIVE` and `APP_AGENT_STUB_MODE` in [kubernetes/backend.yaml](kubernetes/backend.yaml).)*

---

## 6. Useful Commands & Troubleshooting

| Problem | Quick Fix |
| :--- | :--- |
| **Pod stuck in `ImagePullBackOff`** | You didn't build the image yet (or on `k3d`, forgot `k3d image import`). Check with `kubectl describe pod <pod-name> -n fin-radar`. |
| **Backend pod keeps restarting (`CrashLoopBackOff`)** | Check logs: `kubectl logs -n fin-radar -l app=fin-radar-backend --tail=100`. Usually Postgres isn't ready yet. |
| **Can't connect to Ollama from K8s** | Make sure `OLLAMA_HOST=0.0.0.0:11434` is set on your host and Ollama was restarted. Use `host.rancher-desktop.internal:11434` on Rancher Desktop or `host.k3d.internal:11434` on `k3d`. |
| **Jump into a running backend pod** | `kubectl exec -it deploy/fin-radar-backend -n fin-radar -- bash` |
| **Reset everything in Kubernetes** | `kubectl delete namespace fin-radar` deletes all pods, services, secrets, and the database PVC cleanly. |

---

## 7. Your Next Learning Steps (TODOs Left in the Code)

1. **Build the MCP Server** in `mcp-market-server/` (see `BrazilApisTools.java` & `BrApiDevTools.java`) exposing tools for free-tier APIs:
   - **BrasilAPI Taxas**: `https://brasilapi.com.br/api/taxas/v1` (SELIC, CDI, IPCA)
   - **BrasilAPI CNPJ**: `https://brasilapi.com.br/api/cnpj/v1/{cnpj}`
   - **brapi.dev B3 Quotes**: `https://brapi.dev/api/quote/{ticker}` *(free token via `BRAPI_API_TOKEN`)*
   - **Frankfurter**: `https://api.frankfurter.app/latest?from=USD&to=BRL,EUR`
   - **CoinGecko**: `https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana&vs_currencies=usd,brl&include_24hr_change=true` *(batch symbols into one request; background worker polls every 10 minutes)*
2. **Wire the MCP Client** in `backend/src/main/resources/application.yml` (`spring.ai.mcp.client.enabled=true`) and call it from `LiveAgentService` and `MarketPollingWorker`.
3. **Wire the Spring AI Agent Harness & `@Tool` dashboard actions** in `LiveAgentService.java` so the LLM decides when to add/remove panels in `DashboardService`.
4. **Enable Long-Term Memory / RAG (`pgvector`)**: flip `spring.ai.vectorstore.pgvector.initialize-schema=true`, keep one fixed embedding model (`nomic-embed-text` = 768 dimensions), and attach `VectorStore` + `QuestionAnswerAdvisor`.
