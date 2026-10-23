# Project 2 technical change report

## Scope and integration

Project 2 extends the supplied Project 1 Student Information Management System with a Swing GUI and embedded Apache Derby storage. The six original modules remain: students, courses, grades, enrollments, awards/actions, and classes. The console interface and CSV implementation remain available. The original Project 1 folder was not modified.

The architecture separates `ui`, `service`, `model`, and `dao` packages. `DaoFactory` selects file or JDBC persistence; `DerbyDatabase` initializes and upgrades the schema and coordinates transactions. `GpaPolicy` isolates the five-point conversion rule. The GUI contains eight pages including the dashboard and reports.

## Functional improvements made during development

| Area | Result |
|---|---|
| Student profiles | All 12 fields are persisted in Derby. College/major/class filtering, editing, deletion impact, and deletion audit are available in the GUI. Missing and unrecognized gender values are reported separately. |
| Courses and enrollments | Category filtering and reset work together. A course with related grades or enrollments cannot change credits, category, or semester. Completion state and credit totals remain distinct. |
| Grades and trends | Corrections require a reason and store the old/new scores and time in the same transaction. Semester trends use parsed year and term values, so short and long formats sort chronologically. |
| Awards and actions | Add/edit share type-specific rules for optional positive monetary amounts and competition credits; disciplinary actions require a blank amount. |
| GUI responsiveness | Student options, cascading filters, charts, reports, and selected form reads use background loading. Newer refreshes supersede older responses; failures restore the previous usable state. |
| CSV migration | Import reuses the relevant manual-entry validation and rejects malformed dates, semesters, credits, amounts, headers, and duplicates before writing business tables. |
| CSV export | All export entries confirm replacement of existing files. Single exports stage a temporary file, and batch exports stage files and keep backups for rollback on catchable errors. The user can choose Excel-safe or raw output for formula-like cells. |

These are application features and implementation findings. They do not claim that every operating system, spreadsheet application, or dataset size has been manually exercised.

## English localization (23 October 2026)

Runtime GUI and CUI labels, prompts, validation messages, table headings, report/CSV headings, and generated demo values were translated into English. The six supplied sample CSV tables now use English names, categories, and column headers while retaining stable IDs and row counts. The source tests were updated to assert the English behavior.

Schema version 4 replaces the old award/action type constraint and converts existing type codes and amount units to English on database upgrade. A fresh English preview uses `preview-project2.cmd` and the isolated `data/derby-english-preview/` database, so it does not overwrite the earlier `data/derby-project2/` records. Stored free-text in an older database is not automatically translated: names, titles, and notes may be genuine user data and should not be silently rewritten. To show a fully English sample, use the isolated preview launcher.

The README, architecture explanation, demo outline, this report, and the actual AI development record are in English. Earlier Chinese prompts in the AI record are translated by meaning and labeled as such. Historical Git commit messages are unchanged. No commit or push was made for this localization pass.

## Verification and limits

The established JUnit 4 suite contained 114 tests before localization. It covers database persistence and rollback, file and CSV behavior, validation, statistics, and asynchronous UI logic. Localization-specific checks include the English CSV and validation expectations plus a schema-upgrade test for existing award/action records. The current full package build passed 115 JUnit 4 tests with no failures, errors, or skips; Surefire reports are under `target/surefire-reports/`.

The eight current English GUI pages were captured under `verification/english-ui/` and visually reviewed. A real-window smoke run covered all eight pages, creation and editing across the six modules, validation recovery, grade-correction audit, and Derby restart. A separate GUI regression passed the filter, sort, edit, cancellation, deletion, and export flows. The seven CSV export entries passed 21 first-export, overwrite, and cancellation checks; cancelled exports retained both original bytes and modification times. Four report-student dropdown checks passed, including event-thread responsiveness, stale-result suppression, failure recovery, and a subsequent successful reload. Seven independent-process checks passed. Earlier build evidence remains under `verification/`. The student can open `preview-project2.cmd` to review the same interface interactively before submitting or recording a video. Files in `target/` and local Derby databases are runtime artifacts and are not tracked on GitHub.
