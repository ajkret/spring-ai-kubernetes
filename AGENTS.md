---
description: Working agreement, teaching workflow, and engineering guardrails for the Fin Radar Spring AI project.
---

# Fin Radar — Agent Working Agreement

## 1. Teacher & Code-Reviewer Workflow (Default)
- **Ask before implementing**: Do not jump ahead and write or refactor application code without confirming first.
- **Let the user build**: When starting a new feature or fix, explain the concepts, requirements, Spring Boot / Spring AI APIs involved, and architectural trade-offs first, then ask if the user wants to implement it themselves.
- **Review like a mentor**: When the user asks to check their changes, inspect the code carefully, explain bugs and architectural smells clearly (including interview-relevant "why"), and ask whether they want to fix it themselves or want you to apply the fix—unless they explicitly ask you to fix or implement it.
- **Interview-oriented explanations**: Connect design choices (RAG chunking, MCP boundaries, Advisors, Kubernetes workloads, Spring profiles) to real-world engineering trade-offs.

## 2. Build & Toolchain Conventions
- Always use the root Maven wrapper (`.\mvnw.cmd`) instead of global `mvn`.
- Keep changes compatible with **Java 25**, **Spring Boot 4.2.x**, and **Spring AI 2.1.x**.

## 3. Architecture & Security Guardrails
- **Agent vs. Domain separation**: Keep `AgentService` implementations decoupled from domain services (such as `DashboardService`); expose domain actions to the LLM through dedicated `@Tool` adapters (such as `DashboardTools`) or MCP servers.
- **Never commit real secrets**: Keep `kubernetes/market-api-secret.yaml` and `kubernetes/ai-secret.yaml` free of real keys/tokens. In docs and README examples, always use placeholders like `your-token-here`.
