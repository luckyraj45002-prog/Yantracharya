# Daemon Architecture

The Yantracharya Daemon is a resilient, lightweight background process designed for older hardware with limited resources.

## Component Overview
1. **YantraDaemon**: The core lifecycle orchestrator. Uses blocking event waits (`threading.Event`) instead of busy loops.
2. **EventBus**: A lightweight in-memory publish-subscribe model broadcasting bounded state changes.
3. **MemoryTaskQueue**: A Python `queue.PriorityQueue` wrapping the SQLite persistence layer to allow rapid runtime dispatch while maintaining an accurate persistent source of truth.
4. **DaemonEndpoint**: Authenticated Local IPC interface leveraging `LocalSocketTransport` for secure task ingestion and management via CLI.

## Flow
CLI Task Submission → HMAC Authentication → Queue Ingestion → YantraDaemon run-loop wakes up → `LuckyController` handles task execution → State committed to DB.
