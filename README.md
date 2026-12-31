# UMT Guard Roster Scheduling System — Prototype

Runnable prototype for the **AI-Assisted Security Guard Roster Scheduling System** (CSF4984 Final Year Project I, Universiti Malaysia Terengganu).

It implements the six use cases (UC-01 to UC-06) and all 25 functional requirements (FR-01 to FR-25) from the SRS, with a constraint-based roster generation engine, approval and publishing workflow, records and PDF/CSV export.

![Dashboard](docs/screenshots/shot-dashboard.png)

## Quick start (Windows + XAMPP)

The prototype is a plain Java Servlet/JSP web application deployed to Apache Tomcat. No Maven is required.

**Prerequisites**
- JDK 8 or newer (`javac` on PATH, or `JAVA_HOME` set)
- Apache Tomcat 8.5 or 9 (`CATALINA_HOME`, default `C:\xampp\tomcat`)
- MySQL or MariaDB listening on `127.0.0.1:3307` with user `root` and blank password (XAMPP MariaDB default)

**Option A — one command**

```bat
start-dev.bat
```

This builds and deploys the app, starts the local XAMPP MariaDB on port 3307 with a fresh data folder under `%LOCALAPPDATA%\UMTGuardRoster\mariadb-data` if needed, starts Tomcat, and opens:
**http://localhost:8080/guard-roster/**

**Option B — manual**

```bat
build.bat
```

Then start MySQL/MariaDB on port 3307 and start Tomcat (`%CATALINA_HOME%\bin\startup.bat` or `catalina.bat run`), and open the URL above.

On first run the application creates the nine tables in the `guard_roster` database and loads the default UMT data: 36 operational guards, 7 duty posts, 3 shifts, one Administrator account and the default weekly scheduling rule. No manual SQL is needed. `sql/schema.sql` is included for reference.

**Database settings** (set as environment variables before starting Tomcat):

| Variable | Default |
|---|---|
| `GUARD_DB_URL` | `jdbc:mysql://127.0.0.1:3307/guard_roster?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kuala_Lumpur&characterEncoding=UTF-8&useUnicode=true` |
| `GUARD_DB_USER` | `root` |
| `GUARD_DB_PASSWORD` | *(blank)* |

If you use the normal MySQL service on port 3306 instead, set `GUARD_DB_URL` to that port and include your password.

## Demo accounts

| Role | Username | Password |
|---|---|---|
| Administrator | `admin` | `Admin@123` |
| Security Guard | `G-001` | `Guard@123` |

All 36 guard accounts (`G-001` to `G-036`) use the temporary password `Guard@123` and are stored as salted BCrypt hashes. Guard usernames equal their staff numbers.

## Supervisor demo flow

1. **Sign in as `admin`** — opens the Dashboard with active guard count, posts per shift, draft status and uncovered slots.
2. **User Accounts** — create an account, reset a password, deactivate or activate an account. Deactivating your own account or the last active administrator is blocked.
3. **Security Guards** — search, view, add, edit, deactivate or delete guards. Open a guard to add approved leave; leave on dates already used by a Draft shows a conflict warning.
4. **Checkpoints & Duty Posts** — manage gates, checkpoints and patrol posts. Staff requirement changes apply to future rosters only; posts used in a roster cannot be deleted, only deactivated.
5. **Scheduling Rules** — edit the target/maximum shifts, shift-type target, rest days and same-post limit. Invalid values are rejected with the field reason.
6. **Roster Planning** — pick a Monday, prepare the Draft, click **Generate Roster**. The default data (36 guards, 7 posts, 3 shifts, target 6, max 7) gives **252/252 slots covered, 36 extra shifts, 0 unfilled slots**. Select any cell to inspect post counts and assignments, edit or remove an assignment, add a manual assignment, or regenerate the Draft.
7. **Approve Roster** — opens the pre-approval checklist and remarks. Any unfilled slot or invalid assignment blocks approval. Approval records approver, time and remarks, and locks the Draft.
8. **Publish Roster** — only an Approved week can be published. It becomes visible to guards; publishing a Draft is blocked.
9. **Sign in as `G-001`** — opens the mobile-friendly **My Schedule** page showing only that guard's own Published duties and rest days. A guard cannot open administrator URLs or another guard's schedule (403).
10. **Published Roster / Roster Records** — read-only views with filters; records can be exported as PDF or CSV. A Published week becomes Archived automatically at Monday 00:00 MYT after its Sunday ends.

The local demo database is left with three example weeks: a Published week (`2026-12-28`), a generated Draft week (`2027-01-04`) and an Archived week (`2026-12-21`). On a fresh database there are no weeks until you prepare one.

## Screens

| Screen | Description |
|---|---|
| Login | Shared sign-in for Administrator and Security Guard |
| Dashboard | Summary cards, week-at-a-glance coverage grid, quick actions and recent records |
| User Accounts | Search/filter, create, reset password, activate/deactivate |
| Security Guards | Search/filter, add, edit, view, deactivate/delete |
| Guard Details & Leave | Profile, linked account, approved leave and draft-conflict warning |
| Checkpoints & Duty Posts | Post CRUD, staff requirement, shift pattern and weekly slots |
| Scheduling Rules | Active rule form with validation and explanation |
| Roster Planning | Week picker, Draft/Approved/Published actions, 7×3 grid, selected-shift panel, edit/add modals, approval checklist, fairness table |
| Published Roster | Read-only filtered view with print and PDF/CSV export |
| Roster Records | Search, status/date filters, read-only record view, PDF/CSV export |
| Guard My Schedule | Responsive 7-day card view of the logged-in guard's own Published duties |

More screenshots are in [`docs/screenshots`](docs/screenshots).

## Architecture

The implementation follows the SDD's layered design:

- **Presentation** — JSP views under `src/main/webapp/WEB-INF/views`, shared CSS/JS and JSTL
- **Controllers** — `AuthServlet`, `AccountServlet`, `GuardServlet`, `CheckpointServlet`, `RuleServlet`, `RosterServlet`, `PublishedServlet`, `RecordServlet`, `ScheduleServlet`, `DashboardServlet`
- **Services** — `AuthService`, `GuardService`, `CheckpointService`, `RosterService`, `RecordService`, `RosterGenerationEngine`
- **Data access** — `UserGuardDao`, `ReferenceDao`, `RosterDao` using JDBC prepared statements
- **Database** — MySQL/MariaDB with the nine SDD tables: `USER_ACCOUNT`, `SECURITY_GUARD`, `GUARD_LEAVE`, `CHECKPOINT`, `SHIFT`, `SCHEDULING_RULE`, `ROSTER_WEEK`, `ROSTER_ASSIGNMENT`, `ROSTER_APPROVAL`

`RosterGenerationEngine` is the AI-assisted constraint-based scheduler. It fills every post/shift slot first, then balances total shifts, A/B/C shift mix, repeated posts and extra shifts. It respects active guards, approved leave, active posts and no double-booking. Missing capacity is reported as unfilled slots rather than hidden.

Security and quality features include BCrypt password hashing, session role checks, CSRF tokens on every POST form, a unique `(GuardID, DutyDate, ShiftID)` constraint, transactional writes, server-side validation and plain-English error messages. PDF export is generated in-process; CSV uses UTF-8 with BOM.

See [`docs/REQUIREMENT-MAP.md`](docs/REQUIREMENT-MAP.md) for the FR-by-FR mapping to screens, code and demo evidence.

## Project layout

```
PROTOTYPE/
├─ build.bat                     build + deploy to Tomcat
├─ start-dev.bat                 build, start DB/Tomcat, open browser
├─ scripts/dev-start.ps1         dev launcher
├─ scripts/stop-local.ps1        stop Tomcat (and optionally local DB)
├─ sql/schema.sql                reference DDL (app also auto-creates)
├─ docs/
│  ├─ REQUIREMENT-MAP.md         FR to screen/code/demo mapping
│  └─ screenshots/               UI evidence captured from the running app
├─ src/main/java/my/umt/guardroster/
│  ├─ model/      domain and view models
│  ├─ db/         connection, schema creation, default seed, archive job
│  ├─ dao/        account/guard, reference and roster data access
│  ├─ service/    business rules and roster generation engine
│  ├─ util/       escaping, date helpers and PDF writer
│  └─ web/        servlets, base controller and startup listener
├─ src/main/webapp/
│  ├─ css/app.css, js/app.js
│  ├─ index.jsp
│  └─ WEB-INF/
│     ├─ web.xml
│     ├─ lib/     MySQL connector, JSTL, jBCrypt
│     └─ views/   JSP screens
└─ build/, dist/                 generated output (ignored by Git)
```

## GitHub

The folder is Git-ready with `.gitignore` and committed dependency jars in `WEB-INF/lib` so it can be built without Maven. Git is not installed on this workstation, so the repository has not been initialised yet. When Git is available or on GitHub Desktop:

```bat
cd "C:\Users\TUF\OneDrive\Desktop\FYP\PROTOTYPE"
git init -b main
git add .
git commit -m "Add guard roster prototype with web UI, scheduler and tests"
git remote add origin https://github.com/<your-user>/<your-repo>.git
git push -u origin main
```

Before pushing, make sure the remote repository is **private** or intended to be public. Do not commit real staff data or passwords. The demo accounts are seed data for the prototype only.

## Notes and limitations

- The prototype uses deterministic constraint-based scheduling; it does not call an external AI/cloud API (as specified in the SDD).
- Email, SMS, payroll and HR integrations are out of scope, per the SRS.
- The local demo runs over HTTP on localhost. Production deployment should terminate HTTPS in front of Tomcat to meet NFR-03.
- The default database port is `3307` (XAMPP MariaDB). Change `GUARD_DB_URL` if your MySQL listens elsewhere.
- Automatic archive runs on application startup and before Published/Records/Dashboard views, using `Asia/Kuala_Lumpur` time.
- If Tomcat was already running before `build.bat`, restart it (or use the Tomcat Manager reload) so the new `guard-roster` directory is picked up.
