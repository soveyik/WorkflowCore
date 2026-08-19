# WorkflowCore (SagaFlow Engine)

> Modular, High-Performance Workflow & Event Orchestration Engine in Java 17

WorkflowCore (also known as SagaFlow) is an enterprise Java workflow orchestration engine designed to execute sequential and parallel task pipelines.

In distributed microservice architectures or multi-step enterprise workflows, partial failures pose consistency risks. When any step fails mid-pipeline, **WorkflowCore** automatically triggers a **Saga Compensation Mechanism**, traversing completed steps in reverse **Last-In, First-Out (LIFO)** stack order to execute rollback actions and guarantee system consistency.

---

## Architectural Features & Design Patterns

### 1. Saga Pattern (Orchestrator)
- Maintains an internal LIFO compensation stack (`Deque<WorkflowStep>`).
- As steps complete successfully, they are pushed onto the stack.
- If a step fails, the engine transitions to `COMPENSATING` state and pops steps one-by-one to invoke `.compensate(context)`.

### 2. Builder Pattern (`WorkflowBuilder`)
- Fluent API syntax to construct workflow pipelines:
  ```java
  Workflow workflow = Workflow.builder("E-Commerce Order Pipeline")
          .step(new PaymentStep(150.00))
          .step(new InventoryStep("LAPTOP-PRO-15", 1))
          .thenParallel("Parallel-Billing-Notification",
                  new InvoiceStep(),
                  new NotificationStep("customer@example.com")
          )
          .step(new ShippingStep(false)) // Set to true to trigger Saga rollback
          .build();
  ```

### 3. State Pattern (`WorkflowState`)
- Enum-driven state machine managing lifecycle transitions:
  - `CREATED` -> `RUNNING` -> `COMPLETED`
  - `RUNNING` -> `COMPENSATING` -> `FAILED`

### 4. Composite Pattern (`ParallelStepGroup`)
- Implements `WorkflowStep` interface while containing a list of sub-steps executed concurrently via `CompletableFuture` and thread pools.
- Enforces branch compensation rules if any parallel step fails.

### 5. Thread-Safe Context (`ExecutionContext`)
- Backed by `ConcurrentHashMap<String, Object>` for thread-safe data sharing across sequential and parallel execution branches.
- Generic getter/setter helpers (`get`, `put`, `getOrDefault`).

### 6. Embedded Web Inspector (`WorkflowServer`)
- Uses JDK standard `com.sun.net.httpserver.HttpServer` (zero external dependencies).
- Hosted at `http://localhost:8080`.
- Interactive HTML5/CSS3/JS Web UI with a DAG node canvas, real-time Saga stack visualizer, and streaming terminal console.

---

## Repository Package Structure

```text
WorkflowCore/
├── src/
│   └── com/
│       └── workflowcore/
│           ├── context/
│           │   └── ExecutionContext.java           # Thread-safe data store
│           ├── model/
│           │   ├── StepStatus.java                 # SUCCESS, FAILURE, SKIPPED
│           │   ├── StepResult.java                 # Outcome & message container
│           │   ├── WorkflowState.java              # State pattern enum
│           │   └── WorkflowResult.java             # Execution summary
│           ├── step/
│           │   ├── WorkflowStep.java               # Step interface (execute & compensate)
│           │   ├── AbstractWorkflowStep.java       # Base step implementation
│           │   └── ParallelStepGroup.java          # Composite pattern parallel step
│           ├── engine/
│           │   ├── Workflow.java                   # Immutable workflow definition
│           │   ├── WorkflowBuilder.java            # Fluent API builder
│           │   └── SagaOrchestrator.java           # Core Saga execution engine
│           ├── server/
│           │   ├── WorkflowServer.java             # Embedded HTTP REST server
│           │   └── ServerMain.java                 # Web server runnable entry point
│           └── demo/
│               ├── steps/
│               │   ├── PaymentStep.java            # Charges/refunds money
│               │   ├── InventoryStep.java          # Reserves/restores stock
│               │   ├── InvoiceStep.java            # Generates/cancels invoice
│               │   ├── NotificationStep.java       # Sends confirmation/cancellation SMS
│               │   └── ShippingStep.java           # Simulates shipping & failures
│               └── Main.java                       # Console demo runnable
└── web/
    ├── index.html                                  # Web dashboard layout
    ├── style.css                                   # Dark mode developer inspector styling
    └── app.js                                      # Real-time visualizer & REST client
```

---

## Getting Started

### Prerequisites
- JDK 17 or higher.

---

### 1. Compiling the Project
Open PowerShell or Terminal in the project root directory:

```powershell
$files = Get-ChildItem -Path src -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
javac -encoding UTF-8 -d bin -sourcepath src $files
```

---

### 2. Running the Console Demo (`Main.java`)
Executes Scenario 1 (Successful pipeline) and Scenario 2 (Failed pipeline triggering Saga rollback):

```powershell
java "-Dfile.encoding=UTF-8" -cp bin com.workflowcore.demo.Main
```

---

### 3. Running the Web Inspector (`ServerMain.java`)
Launches the HTTP Web REST Server:

```powershell
java "-Dfile.encoding=UTF-8" -cp bin com.workflowcore.server.ServerMain
```

Once launched, navigate to:
`http://localhost:8080`

---

## E-Commerce Pipeline Demo Scenario

| Step Name | Type | Action (`execute`) | Compensation (`compensate`) |
| :--- | :--- | :--- | :--- |
| **`PaymentStep`** | Sequential | Deducts $150.00 from customer balance. | Refunds $150.00 back to customer balance. |
| **`InventoryStep`** | Sequential | Reserves 1x `LAPTOP-PRO-15` from warehouse. | Restores 1x `LAPTOP-PRO-15` to stock. |
| **`InvoiceStep`** | Parallel | Generates invoice `#INV-2026-90210`. | Voids invoice in financial ledger. |
| **`NotificationStep`** | Parallel | Sends confirmation SMS/Email to customer. | Sends order cancellation notice. |
| **`ShippingStep`** | Sequential | Dispatches package or simulates carrier failure. | Recalls shipping courier dispatch label. |

---

## REST API Reference

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/` | Serves the Web Dashboard UI (`index.html`). |
| `GET` | `/api/workflows` | Returns available pre-built workflows in JSON. |
| `POST` | `/api/execute` | Executes a workflow simulation (`{"type": "success"}` or `{"type": "failure"}`). |

---

## License
MIT License.
