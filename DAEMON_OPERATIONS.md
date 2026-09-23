# Daemon Operations

The Yantracharya Daemon hosts the event loop allowing background ingestion of tasks via authenticated local IPC.

## CLI Commands
- `python -m yantra.cli daemon start`: Initializes the foreground event-loop to listen for tasks. Press `Ctrl+C` to gracefully shut down.
- `python -m yantra.cli daemon status`: Sends an IPC healthcheck to verify if the daemon is ONLINE and returns the queue size.
- `python -m yantra.cli task create "TITLE" --mode daemon`: Connects to the daemon's IPC endpoint and queues the task for background execution.
- `python -m yantra.cli task cancel [ID]`: Submits a cancellation request over IPC to preemptively drop a task from the queue or halt its execution.

## Recovery
Upon `daemon start`, the memory queue instantly queries the SQLite Database via `TaskEngine.list_tasks(limit=50)` and dynamically reloads all tasks currently lingering in the `PENDING` state, guaranteeing seamless resilience across reboots.
