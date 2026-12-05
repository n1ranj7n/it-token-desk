# IT Token Desk

**An IT Helpdesk Token Management System, built end to end as my Software Application Design (SAD) mini project.**

Niranjan Subash · Reg. No. 240958011 · B.Tech CS and Financial Technology, Semester V · Manipal Institute of Technology · October 2026

![Java](https://img.shields.io/badge/Java-17%2B-orange) ![Swing](https://img.shields.io/badge/UI-Swing-blue) ![Tests](https://img.shields.io/badge/tests-79%20passing-brightgreen) ![Coverage](https://img.shields.io/badge/white--box%20coverage-100%25-brightgreen)

---

## What it is

Every company has the same problem: someone's laptop dies, the Wi-Fi drops, an account gets locked, and the request disappears into a WhatsApp group or a corridor conversation. Nobody knows who is handling it, how urgent it is, or whether it was ever fixed.

IT Token Desk is a desktop application for the IT helpdesk of a fictional company, **Vertex Solutions Pvt. Ltd.** It replaces that chaos with a proper process:

1. An **employee** raises a *token* describing the problem, its impact and its urgency.
2. The system **computes a priority** (P1 to P4) and an **SLA deadline** automatically.
3. It **assigns the token** to the least busy technician who actually has the right skill.
4. The **technician** works it through a defined life cycle and resolves it.
5. The **employee confirms** the fix and rates it, or reopens it if it isn't fixed.
6. The **IT manager** watches SLAs, escalates anything overdue, reassigns work, reads reports and manages accounts.

What makes this project more than a CRUD app is that **every rule in the code traces back to a written requirement, a design diagram and a test case.** The software is the last step of a full SAD process, not the first.

---

## How I designed it

I treated this like a real software engineering project and went through every phase the course covers. The full 108 page report is in [`Documentation/`](Documentation/), and every diagram is in [`Diagrams/`](Diagrams/).

### 1. Life cycle model: iterative waterfall

I chose the **iterative waterfall model**. Helpdesk requirements are well understood and unlikely to change mid project, and each phase needed a clear, reviewable output (SRS, analysis models, design models, code, test results).

I used the "iterative" part in practice, not just on paper:
* While drawing the level 2 DFDs I realised the **reopen rule needed its own check**, so I went back and refined requirement R4.5 in the SRS.
* While writing white-box tests I **simplified the assignment algorithm** so its control flow graph had fewer independent paths, which made it easier to test fully.

| Phase | What I produced |
|---|---|
| Feasibility study | Problem statement and scope |
| Requirements analysis | SRS (IEEE 830 structure), axiomatic and algebraic specifications |
| Design | DFDs, data dictionary, structure charts, full UML |
| Coding and unit testing | Java implementation and 79 JUnit tests |
| Integration and system testing | Full GUI run for every role, screenshots, test report |
| Maintenance | Limitations and future work list |

### 2. Requirements (SRS)

The SRS follows **IEEE Std 830**, with each functional requirement written in Rajib Mall's format (input, output, processing).

* **27 functional requirements** across 7 groups: R1 Authentication, R2 Raise Token, R3 Assign Token, R4 Process Token, R5 Monitor SLA, R6 Reports, R7 Manage Users.
* **7 non-functional requirements**:

| ID | Category | Requirement |
|---|---|---|
| N1 | Performance | Every action, including an SLA scan over 1,000 tokens, finishes in under 1 second |
| N2 | Security | Salted SHA-256 password hashes, lockout after 3 wrong attempts, users only act on their own tokens |
| N3 | Reliability | Every change is written to disk immediately |
| N4 | Usability | A new employee can raise a token in under 2 minutes with no training |
| N5 | Maintainability | Business rules live in a separate package with no UI or file code, all covered by tests |
| N6 | Portability | Runs unchanged on Windows, macOS and Linux with Java 17+ |
| N7 | Auditability | Every status change is logged with time, actor and reason |

A **traceability matrix** links every requirement forward to its DFD process, the exact method that implements it, and the test cases that verify it. For example, R2.2 (Compute Priority) maps to DFD process 2.2, `PriorityCalculator.computePriority()`, and tests BB-01 to BB-12.

### 3. Formal specification

The key operations (computing priority, computing the SLA deadline, selecting a technician, logging in) are specified **axiomatically** with pre and post conditions. For example:

```
function computePriority(impact : Integer, urgency : Integer) : Priority
pre:  1 ≤ impact ≤ 3 ∧ 1 ≤ urgency ≤ 3
post: let s = impact × urgency in
      (s = 9 ⇒ P1) ∧ (s = 6 ⇒ P2) ∧ (3 ≤ s ≤ 4 ⇒ P3) ∧ (1 ≤ s ≤ 2 ⇒ P4)
```

Since the score can only be 1, 2, 3, 4, 6 or 9, the four cases cover every legal input, and anything outside the pre condition throws an exception (verified by BB-07, BB-10, BB-11, BB-12).

The **TokenQueue** (a technician's work list) is specified **algebraically** as an abstract data type with its syntax, exceptions (underflow, novalue) and axioms. It behaves as a priority queue: the most urgent token is served first, and equal priority tokens are served in arrival order. Writing these first forced every edge case to be decided *before* any code existed.

### 4. Structured analysis

Following the DeMarco and Yourdon notation:
* **Context diagram (level 0 DFD)**: the whole system as one bubble with its external entities (Employee, Technician, IT Manager).
* **Level 1 DFD**: seven processes, from 1.0 Authenticate User to 7.0 Manage Users.
* **Seven level 2 DFDs**, one per process.
* **A data dictionary of 75 entries**, with every data flow name defined.

The DFDs were **checked automatically for balancing and completeness**: the diagrams are generated from a single spec file (`Diagrams/source/spec.py`), so a flow can't appear on one level and silently vanish on the next.

### 5. Structured design

Three **structure charts**:
* The **whole system by transaction analysis**, since the main menu dispatches to one transaction per user action.
* **Raise Token by transform analysis**: input (get valid details), central transform (prioritise, set deadline, number, assign), output (store, acknowledge).
* **Monitor SLA**.

The module names in the structure charts are the method names in the code, so you can read a chart and find the code directly.

### 6. Cohesion and coupling

I classified every module's cohesion and coupling and made design decisions specifically to **raise cohesion and lower coupling**:

* **Layering.** Business rules contain no UI or file code. Services coordinate rules. The GUI only displays data and forwards requests.
* **Storage behind an interface.** Every service depends on the `DataStore` interface, never on files. Tests use `InMemoryDataStore`, the app uses `FileDataStore`, and the services don't change at all. A real database could be added the same way.
* **Pure functions for rules.** Priority, SLA, assignment, reopen and report logic take inputs as parameters and return results, so they can be tested with no GUI, no files and no real clock.
* **No global data (no common coupling).** Even the current time is injected as a `Clock` (`MutableClock` in tests), so a test can set the time exactly, for example "7 days and 1 minute after resolution".
* **Encapsulation (no content coupling).** All fields are private.
* **Minimal control coupling.** The only control flags are the login result and the valid flag from token validation, both unavoidable.

I also documented one honest weakness: `TokenService` groups all token transactions, so as a *class* its cohesion is communicational rather than functional. I kept it as one class because it's about 300 lines, and splitting it would have added coupling between the new classes.

### 7. Object-oriented design (UML)

| Diagram | What it shows |
|---|---|
| Activity diagrams (2) | The life of a token, and the SLA monitor run |
| State charts (2) | Token states, and user account states |
| Use case diagram + descriptions | All actors and use cases with full written descriptions |
| Class diagrams (4) | Domain model, enumerations, design classes (service/logic/data), UI classes |
| Collaboration diagrams (2) | Raise Token, Run SLA Monitor |
| Sequence diagrams (3) | Raise Token; Resolve then Confirm or Reopen; Run SLA Monitor |

The **token state chart is the heart of the system**, and it isn't just a picture. The `WorkflowRules` class holds *exactly* this diagram as a transition table, saying which status changes are allowed and which role may make each one:

```mermaid
stateDiagram-v2
    [*] --> New: employee raises token
    New --> Assigned: system / manager assigns
    New --> Cancelled: employee cancels
    Assigned --> InProgress: technician starts
    Assigned --> Cancelled: employee cancels
    Assigned --> Assigned: manager reassigns
    InProgress --> OnHold: technician pauses
    OnHold --> InProgress: technician resumes
    InProgress --> Resolved: technician resolves
    Resolved --> Closed: employee confirms / auto close after 3 days
    Resolved --> Reopened: employee reopens (within 7 days, max 2 times)
    Reopened --> InProgress: technician restarts
    Closed --> [*]
    Cancelled --> [*]
```

So if the diagram and the code ever disagree, the tests catch it (BB-33 to BB-37 test valid transitions, wrong roles, skipped states and final states).

---

## Architecture

```mermaid
flowchart TB
    UI["ui package<br/>Swing screens: Login, Employee, Technician,<br/>Manager panels, dialogs, reports"]
    SVC["service package<br/>AuthService, TokenService, UserService<br/>(coordinates the rules)"]
    LOGIC["logic package (pure rules, no I/O)<br/>PriorityCalculator, TokenValidator,<br/>AssignmentEngine, WorkflowRules,<br/>ReportGenerator, PasswordHasher"]
    DS["DataStore interface"]
    FILE["FileDataStore<br/>(tab separated files)"]
    MEM["InMemoryDataStore<br/>(used by tests)"]
    MODEL["model package<br/>User, Employee, Technician, ITManager,<br/>Token, Comment, HistoryEntry, enums"]

    UI --> SVC
    SVC --> LOGIC
    SVC --> DS
    DS --> FILE
    DS --> MEM
    LOGIC -.uses.-> MODEL
    SVC -.uses.-> MODEL
```

---

## The business rules

All in one place, all enforced in the `logic` package, all tested:

| Rule | Value |
|---|---|
| Priority score | impact (1 to 3) × urgency (1 to 3) |
| Priority | 9 → **P1 Critical**, 6 → **P2 High**, 3 to 4 → **P3 Medium**, 1 to 2 → **P4 Low** |
| SLA (resolve within) | P1: 4 h, P2: 8 h, P3: 24 h, P4: 48 h |
| Auto assignment | Active, unlocked technician skilled in the category with fewer than 5 active tokens; lowest load wins; ties broken by user ID |
| Escalation | The SLA monitor flags tokens past their deadline (except On Hold) and raises priority one level, never twice |
| Reopen | By the employee, within 7 days of resolution, at most 2 times |
| Auto close | Resolved tokens close after 3 days with no response |
| Login lockout | 3 consecutive wrong passwords lock the account until the IT manager unlocks it |
| Validation | Title 5 to 100 chars, description 10 to 1000 chars (trimmed), category required; all errors reported together |

Token categories: Hardware, Software / Application, Network / Internet, Account & Access, Email, Printer / Scanner, Other.

---

## Testing

**79 automated JUnit 4 tests. All 79 pass.** Every test has an ID, a technique, an input and an expected output, and the runner writes them all to [`Testing/test-results.csv`](Testing/test-results.csv).

### Black-box testing (BB-01 to BB-52)

Designed from the SRS only, without looking at the code, using **equivalence class partitioning** and **boundary value analysis**:

| Area | Tests | Examples |
|---|---|---|
| Priority and SLA | BB-01 to BB-15 | Every output class P1 to P4, score 3 vs 2 boundary, impact/urgency at min−1, min, max, max+1, deadline crossing a month end |
| Token validation | BB-16 to BB-28 | Title and description at min−1, min, max, max+1; blank input; all fields invalid at once |
| Workflow | BB-29 to BB-37 | Reopen at 7 days −1, exactly 7 days, 7 days +1; reopen count limit; wrong role; skipped state; final state |
| Authentication | BB-38 to BB-43 | Case insensitive user IDs, failed attempts at max−1 and max, deactivated account |
| SLA monitor | BB-44 to BB-48 | Exactly at the deadline vs one minute after; On Hold excluded; no double escalation; auto close boundary |
| Reports and users | BB-49 to BB-52 | Statistics, empty input, invalid user details, unlock |

### White-box testing (WB-01 to WB-19)

Designed from the code: I drew **control flow graphs**, calculated **McCabe's cyclomatic complexity V(G)**, and wrote one test per **independent path**:

| Method | Technique | Tests |
|---|---|---|
| `AssignmentEngine.selectTechnician()` | 5 independent paths + condition coverage of the eligibility check | WB-01 to WB-09 |
| `WorkflowRules.canReopen()` | 4 independent paths | WB-10 to WB-13 |
| `AuthService.login()` | 6 independent paths | WB-14 to WB-19 |

The CFG node numbers are written as comments in the source code (`// node 3`), so you can match each line to the graph in the report.

### Service unit tests (UT-01 to UT-08)

Branch tests of `TokenService`: valid and invalid raise, no eligible technician, load balancing, ownership checks, manual reassignment, and **one full life cycle test that walks the state chart end to end**.

### Coverage: 100% statement and branch

| Method | Statement | Branch |
|---|---|---|
| `PriorityCalculator.computePriority()` | 10/10 | 4/4 |
| `TokenValidator.validate()` | 14/14 | 5/5 |
| `WorkflowRules.canReopen()` | 8/8 | 3/3 |
| `AuthService.login()` | 20/20 | 5/5 |
| `AssignmentEngine.selectTechnician()` | 14/14 | 4/4 |
| `AssignmentEngine.isEligible()` | 1/1 | 1/1 |

I didn't want to add a coverage library, so I wrote my own: **`CoverageTracer`** uses the JDK's own debugger interface (JDI) to set line breakpoints on the white-box target methods, runs the tests, and records which lines and which branch outcomes were actually hit. Full report: [`Testing/coverage-report.txt`](Testing/coverage-report.txt).

---

## Run it

You need **Java 17 or newer** ([Adoptium](https://adoptium.net) is free).

```
cd "Source Code"
run.bat
```

or `java -jar ITTokenDesk.jar`. The first run creates a `data` folder with demo users and 12 demo tokens. To start fresh: `run.bat --reset`.

| User ID | Role | What to try |
|---|---|---|
| emp01 to emp05 | Employee (HR, Sales, Finance, Operations, Marketing) | emp02 has a resolved token to confirm or reopen |
| tech01 to tech03 | IT Technician | tech03 has an overdue P1 token |
| mgr01 | IT Manager | Click **Run SLA Monitor** on the All Tokens tab and watch it escalate |

Password for every demo account: `pass123`

**Build from source:** `build.bat` (needs a JDK).
**Run the tests:** `run_tests.bat` compiles everything, runs all 79 tests and writes `test-results.csv`.

The application itself uses **no external libraries**. JUnit and Hamcrest in `lib/` are only for the tests.

---

## Screenshots

| | |
|---|---|
| ![Login](Screenshots/01_login.png) | ![Wrong password](Screenshots/02_login_wrong_password.png) |
| Login | Wrong password shows attempts left (R1.2) |
| ![Raise token](Screenshots/04_raise_token_form.png) | ![Validation](Screenshots/05_raise_token_validation.png) |
| Raise a token, priority shown live | All validation errors reported together |
| ![Technician queue](Screenshots/07_technician_queue.png) | ![Auto assigned](Screenshots/15_new_token_auto_assigned.png) |
| Technician work queue | New token auto assigned to the least busy technician |
| ![Before SLA](Screenshots/09_manager_all_tokens_before_sla.png) | ![After SLA](Screenshots/10_manager_all_tokens_after_sla.png) |
| Manager view before the SLA monitor | After: overdue tokens escalated |
| ![Reports](Screenshots/11_manager_reports.png) | ![Users](Screenshots/12_manager_users.png) |
| Reports and statistics | User management: add, unlock, activate, deactivate |

---

## Repository layout

```
Documentation/      Full SAD report (PDF and DOCX, 108 pages)
Diagrams/           All 31 diagrams (PNG), plus the Python source that generates them
  source/           spec.py holds the DFD spec; dfd.py, structure_charts.py, uml_*.py draw it
Screenshots/        15 screenshots of every role's screens
Testing/            test-results.csv (all 79 tests) and coverage-report.txt
Source Code/
  src/com/itdesk/
    Main.java       Entry point
    model/          Domain classes and enums
    logic/          Pure business rules (no I/O)
    service/        Services that coordinate the rules
    data/           DataStore interface + file and in-memory implementations
    ui/             Swing screens
  test/com/itdesk/
    blackbox/       BB-01 to BB-52
    whitebox/       WB-01 to WB-19, UT-01 to UT-08
    support/        Test runner, CoverageTracer, fixtures, screenshot tool
  lib/              JUnit 4.13.2, Hamcrest 1.3 (tests only)
```

---

## Limitations and future work

What I know isn't perfect yet:
* SLA deadlines are counted in calendar hours, not working hours, and On Hold time isn't added back to the deadline.
* It runs on one computer; it isn't a networked, multi user system.
* Notifications are in app only, with no email.

Where it could go, all without changing the core design:
* **A relational database**: just another implementation of `DataStore`.
* **A web front end** over the same service layer.
* **Email notifications** on assign, resolve and escalate.
* **Business hours SLAs** with a holiday calendar.
* **A knowledge base** built from resolution notes, so common problems get solved without a token.

---

*Built by Niranjan Subash for the Software Application Design course, MIT Manipal, 2026.*
