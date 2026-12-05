# IT Token Desk: IT Helpdesk Token Management System

SAD Mini Project, Niranjan Subash (Reg. No. 240958011)

A desktop application (Java Swing) for the IT helpdesk of a fictional company, Vertex Solutions Pvt. Ltd.
Employees from any department raise a **token** for an IT problem. The system works out its priority and
SLA deadline, assigns it to the least-busy technician with the right skill, and tracks it until the
employee confirms the fix. The IT Manager monitors SLAs, reassigns work, sees reports and manages users.

## Run it

You need **Java 17 or newer** (free from https://adoptium.net). Then double-click **`run.bat`**,
or from a terminal in this folder:

```
java -jar ITTokenDesk.jar
```

The first run creates a `data` folder next to the jar and fills it with demo users and 12 demo tokens.
To start again from fresh demo data: `run.bat --reset`.

| User ID | Role | Notes |
|---|---|---|
| emp01 to emp05 | Employee (HR, Sales, Finance, Operations, Marketing) | emp02 has a resolved token to confirm or reopen |
| tech01 to tech03 | IT Technician | tech03 has an overdue P1 token |
| mgr01 | IT Manager | Try **Run SLA Monitor** on the All Tokens tab |

Password for every demo account: **pass123**

## Build from source

`build.bat` compiles everything in `src` and rebuilds `ITTokenDesk.jar` (needs a JDK, not only a JRE).
No external libraries are used by the application.

## Run the tests

`run_tests.bat` compiles the app and the tests and runs all 79 JUnit 4 tests (the JUnit jars are in `lib`).
It writes `test-results.csv`: one row per test case with its ID, technique, input, expected result and
the real outcome.

`com.itdesk.support.CoverageTracer` measures statement and branch coverage of the white-box target
methods using the JDK's debugger interface (no coverage library needed). The command is printed by
`run_tests.bat`.

## Folder layout

```
src/com/itdesk/
  Main.java                  entry point
  model/                     User (Employee, Technician, ITManager), Token, Comment, HistoryEntry, enums
  logic/                     PriorityCalculator, TokenValidator, AssignmentEngine, WorkflowRules,
                             ReportGenerator, PasswordHasher (pure business rules, no I/O)
  service/                   AuthService, TokenService, UserService, DemoDataSeeder
  data/                      DataStore interface, InMemoryDataStore, FileDataStore (tab-separated files)
  ui/                        Swing screens: LoginFrame, MainFrame, Employee/Technician/Manager panels,
                             RaiseTokenDialog, TokenDetailDialog, ReportsPanel, UsersPanel
test/com/itdesk/
  blackbox/                  equivalence class and boundary value tests (BB-01 to BB-52)
  whitebox/                  path, condition and branch tests (WB-01 to WB-19, UT-01 to UT-08)
  support/                   TestCase annotation, TestReportRunner, CoverageTracer, ScreenshotTool
lib/                         junit-4.13.2.jar, hamcrest-core-1.3.jar (tests only)
```

## Business rules in one place

| Rule | Value |
|---|---|
| Priority score | impact (1-3) x urgency (1-3) |
| Priority | 9 = P1 Critical, 6 = P2 High, 3-4 = P3 Medium, 1-2 = P4 Low |
| SLA (resolve within) | P1 4 h, P2 8 h, P3 24 h, P4 48 h |
| Auto-assignment | active, unlocked technician skilled in the category, fewer than 5 active tokens, lowest load first, ties by user ID |
| Escalation | SLA monitor flags a token whose deadline has passed (not while On Hold) and raises its priority one level |
| Reopen | by the employee, within 7 days of resolution, at most 2 times |
| Auto-close | resolved tokens close automatically after 3 days without a response |
| Login lockout | 3 consecutive wrong passwords lock the account; the IT Manager unlocks it |
