# Requirement to Prototype Map

This table maps the SRS requirements to the running prototype. Use it when updating **Prototype progress** on the RTM site: choose the FR, set the status, and attach a screenshot or a short screen recording as evidence.

## Functional requirements

| FR | Requirement (short) | Prototype implementation | Screen / how to demo |
|---|---|---|---|
| FR-01 | Log in | `AuthServlet`, `AuthService.authenticate`, BCrypt check, Active-status check, shared error message | **Login** — try `admin`/`Admin@123`, `G-001`/`Guard@123`, wrong password, inactive account |
| FR-02 | Role-based access | Session role filter in `BaseServlet.requireAdmin/requireGuard`; controller-level ownership check | Log in as `G-001`, open `/dashboard` -> 403; open `/schedule` -> allowed |
| FR-03 | Manage user accounts | `AccountServlet`, `AuthService.createAccount/resetPassword/setAccountStatus`; own/last-admin guard | **User Accounts** — create, reset password, deactivate; Deactivate button hidden for your own account; service blocks last admin |
| FR-04 | Log out | `LogoutServlet` invalidates the HTTP session | **Sign out** button; `GET /logout` is not allowed |
| FR-05 | Add security guard | `GuardServlet` create action creates `USER_ACCOUNT` + `SECURITY_GUARD` in one transaction; unique staff number/email | **Security Guards → Add Guard** |
| FR-06 | View and update guard | Search by name/staff/phone/email; edit profile and linked account | **Security Guards** search, View, Edit; duplicate or invalid values rejected |
| FR-07 | Deactivate or delete guard | `GuardService.deleteGuard` checks roster + leave history; otherwise sets guard and login Inactive | Open guard with history: delete unavailable; deactivate works. Add a new guard with no history to see Delete |
| FR-08 | Record approved leave | `GuardService.addLeave` validates date range and overlap; engine reads leave; draft-conflict warning | **Guard Details & Leave → Add Leave**; try reversed range and overlap; then generate a roster covering the dates |
| FR-09 | Add checkpoint or duty post | `CheckpointServlet`, `CheckpointService.save`; type in Gate/Checkpoint/Patrol; staff 1–20; unique name; saved Active | **Checkpoints & Posts → Add Post**; test 0, 21, decimal, duplicate name |
| FR-10 | View and update post | Edit post form; staff change applies to future generations only because assignments store `CheckpointID` | Edit a post, generate a future week, confirm the new requirement; old week unchanged |
| FR-11 | Deactivate or delete post | `postHasRosterHistory` hides Delete and service blocks it; Deactivate sets `IsActive = false` | Post used in a roster shows "delete unavailable"; unused post can be deleted |
| FR-12 | Configure scheduling rule | `RuleServlet`, `RosterService.saveRule` validates all ranges and target ≤ maximum | **Scheduling Rules** — save valid values; try target 8/max 7, max 4, max 8, negative |
| FR-13 | Prepare weekly roster | `RosterService.prepareWeek`; requires Monday; existing weeks open; non-Monday rejected; locked weeks read-only | **Roster Planning** week picker and Prepare Draft Week; try a non-Monday date |
| FR-14 | Generate weekly roster | `RosterGenerationEngine` + `RosterDao.replaceAssignments` in one transaction | **Generate Roster** on a Draft week. Default data: 252/252 covered, 36 extra shifts, 0 unfilled, 36 guards on 7 shifts. Set max to 6 to see 36 unfilled slots flagged |
| FR-15 | View coverage and fairness summary | `RosterService.summary`; 7×3 grid, post counts, fairness table, extra/unfilled counters | **Roster Planning** summary cards, grid cells and **Fairness snapshot** table |
| FR-16 | Edit roster assignment | `RosterService.editAssignment/addAssignment/deleteAssignment`; checks active guard, approved leave, double-booking, active post; coverage warning | Select a grid cell → Edit / Remove an assignment; try a guard on leave or already assigned to the same date and shift |
| FR-17 | Regenerate draft roster | Generate action replaces all Draft assignments after confirmation; locked weeks reject it | **Regenerate Draft**; open an Approved/Published week and confirm edit/generate controls are hidden |
| FR-18 | Approve weekly roster | `RosterService.approveWeek` runs coverage + validity checks; records approver/time/remarks and locks assignments | **Approve Roster** modal checklist; remove one assignment to see approval blocked |
| FR-19 | Publish weekly roster | `RosterService.publishWeek` requires Approved status; sets Published and timestamp | Approved week shows **Publish Roster**; a Draft has no Publish button and the service rejects it |
| FR-20 | Guard view own schedule | `ScheduleServlet` uses guard ID from session only; `RosterService.guardSchedule` returns only Published weeks for that guard | Log in as `G-001` → **My Schedule**; check own duties/rest days; try `/dashboard` or another guard's week |
| FR-21 | Administrator view published roster | `PublishedServlet`, read-only table and filters by shift, post, guard; no edit controls | **Published Roster** — select week, apply filters, try invalid/none filter, Print/Export |
| FR-22 | Search roster records | `RecordServlet`, `RecordService.search`; status and date range filters; empty-result message | **Roster Records** — search Published/Archived and a date range with no records |
| FR-23 | View archived roster | `RecordServlet` view action; read-only record and approval details | **Roster Records → View** on the Archived week |
| FR-24 | Export roster record | `RecordService.exportCsv/exportPdf`, `PdfExporter`; `Content-Disposition` download; failure shows error and no partial file | **Roster Records → PDF / CSV**; open downloaded files and compare with record view |
| FR-25 | Auto-archive published roster | `Database.archiveEndedWeeks` updates Published weeks with `WeekEndDate < today` to Archived; runs on startup and before views | An old Published week (Sunday passed) appears Archived with assignments and approval kept; current published week remains Published |

## Non-functional requirements

| NFR | How the prototype addresses it | How to check |
|---|---|---|
| NFR-01 | Simple greedy scoring over 36 guards × 252 slots; measured generation around **0.16 s** locally | `Roster Planning → Generate Roster`; time 10 runs. DB has 5-year capacity as rows grow |
| NFR-02 | Indexed joins and one summary pass; local pages measured well under 3 s | Load guards, checkpoints, roster grid and My Schedule with 36 guards and 52 archived weeks |
| NFR-03 | BCrypt hashes (`jBCrypt`, cost 10), no plain-text password storage, HttpOnly session cookie. Local demo is HTTP; production must terminate HTTPS | Inspect `USER_ACCOUNT.PasswordHash`; check `web.xml` cookie config and deployment HTTPS |
| NFR-04 | Role check in `BaseServlet` before every controller action; ownership uses session guard ID; JSP hides admin links from guard | Log in as `G-001`, request `/dashboard`, `/accounts`, `/guards`, `/records` → 403 |
| NFR-05 | Transactions for guard creation, assignment replacement, approval; unique key `uq_guard_date_shift`; approval checks | Duplicate assignment insert is rejected by DB; failed generation leaves prior draft unchanged |
| NFR-06 | Plain-English validation messages, summary cards, modal checklist, 5-minute demo flow | Run the supervisor demo flow end to end |
| NFR-07 | Responsive admin sidebar, guard mobile layout tested at 360 px with 0 px horizontal overflow; Chrome/Edge compatible | Open admin at 1366×768 and guard schedule at 360 px in Chrome and Edge |

## Key evidence files

- Screenshots: `docs/screenshots/`
- Database reference DDL: `sql/schema.sql`
- Scheduler: `src/main/java/my/umt/guardroster/service/RosterGenerationEngine.java`
- Business rules: `src/main/java/my/umt/guardroster/service/`
- Controllers: `src/main/java/my/umt/guardroster/web/`
- Views: `src/main/webapp/WEB-INF/views/`
