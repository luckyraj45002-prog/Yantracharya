# Tech Stack Evaluation

## Core Constraints & Goals
- **Hardware:** Older laptop, low RAM.
- **Execution:** Lightweight local execution.
- **Agents:** Lucky (Desktop) and future Anya (Phone).
- **Features:** Secure permissions, local communication, future voice support, future automation.
- **Team:** Maintainability by a small project/team.

## Stack Analysis

### 1. Python
- **Pros:**
  - *AI/ML Dominance:* Unmatched ecosystem for local AI, voice processing (whisper, TTS), and automation scripts.
  - *Maintainability:* Extremely readable, easy to develop rapidly for a small team.
  - *Automation:* Excellent libraries for OS-level control and scripting.
- **Cons:**
  - *Performance/Resource Usage:* Higher memory footprint and slower execution compared to Go. Can be heavy for an older laptop if not managed carefully.
  - *Deployment:* Distributing as a lightweight standalone executable (especially to a phone) is challenging.

### 2. Go (Golang)
- **Pros:**
  - *Performance:* Extremely fast, compiled, incredibly low RAM footprint (ideal for older laptops).
  - *Concurrency:* Excellent native concurrency (goroutines), perfect for handling multiple local agents, background automation, and local communication servers.
  - *Deployment:* Compiles to a single lightweight binary with no external dependencies.
- **Cons:**
  - *AI/Voice Ecosystem:* Very weak compared to Python. Interfacing with local AI models or voice libraries often requires CGO or running Python alongside it.
  - *Maintainability:* More verbose than Python, slightly steeper learning curve for rapid prototyping.

### 3. Node.js
- **Pros:**
  - *Ecosystem:* Massive ecosystem, especially for UI, WebSockets (local communication), and networking.
  - *Cross-Platform:* Tools like Electron/Tauri (with Rust) or React Native make bridging Desktop (Lucky) and Phone (Anya) easier using a single language (JavaScript/TypeScript).
  - *Asynchronous:* Great for I/O bound tasks and automation.
- **Cons:**
  - *Resource Usage:* High RAM usage (V8 engine), especially if paired with Electron, which violates the "low RAM / older laptop" constraint.
  - *AI/Voice:* Better than Go, but still relies heavily on Python wrappers or external APIs for advanced local AI/Voice.

## Recommendation

**Primary Recommendation: Python (with a strictly modular, API-driven approach)**

*Clear Technical Reasons:*
While Go wins on the "low RAM" constraint, Yantracharya's core identity revolves around AI, voice, and complex automation. Python is the only language that natively and easily supports the tools needed for these features (local LLM bindings, Whisper for voice, OS automation libraries) without massive friction. To mitigate the "older laptop" constraint, Python must be run as a headless background service using lightweight libraries (like FastAPI or standard `http.server`) rather than heavy GUI frameworks. 

*Alternative Consideration (The Hybrid Approach):* Go for the core communication/orchestration engine (lowest RAM) and Python solely as an execution sandbox for AI/voice tasks. *However, for a small team prioritizing maintainability, sticking to a single language (Python) initially is safer.*

## Major Trade-offs
- By choosing **Python**, we trade raw performance and RAM efficiency for development speed and ecosystem availability. We will need to be extremely disciplined about not loading unnecessary libraries into memory.
- We trade easy mobile deployment. Python on mobile (for Anya) is notoriously difficult. The mobile agent will likely need to be a lightweight frontend (e.g., PWA, Flutter, or React Native) that communicates via API with the Python backend.

## What Should Remain Language-Independent
1. **Communication Protocol:** The way Lucky and Anya communicate should use standard, language-agnostic protocols (e.g., REST, WebSockets, or gRPC) utilizing JSON.
2. **Data Storage:** Audit logs, task backlogs, and state should be stored in standard formats (JSON, SQLite) accessible by any language.
3. **Permissions Model:** The rules for what an agent can/cannot do should be defined in generic configuration files (JSON/YAML), not hardcoded in the language.

## What Should Be Reconsidered Later
- **The Core Orchestrator:** If the Python backend becomes too heavy for the older laptop as features grow, the core message router/orchestrator can be rewritten in **Go**, leaving Python only for the AI/Voice specific tasks.
- **Mobile Implementation:** While the backend is Python, the "Anya" phone agent's actual client tech stack will need to be chosen later (e.g., a lightweight web app or mobile app connecting to the local network).
