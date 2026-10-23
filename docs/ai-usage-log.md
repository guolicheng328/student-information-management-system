# AI-assisted development conversation and change record

This document summarizes actual Project 2 discussions and the changes that followed. The user requests below are English translations or close paraphrases of requests originally written in Chinese; they are **not presented as verbatim English chat messages**. AI responses summarize the real analysis, code changes, and verification recorded in the project. This is the only development conversation/log in the Project 2 submission folder.

## 1. Continue from Project 1

**Student request:** Build Project 2 on the completed Project 1 system and integrate the previously discussed GUI and database work.

**AI response and work:** Reviewed the Project 1 source and created a separate Project 2 Maven project. Kept the six business modules, console application, and file storage. Added Swing pages, JDBC DAOs, Derby Embedded, schema upgrades, and explicit import of the Project 1 CSV data. The Project 1 source folder was not edited.

**Result:** A runnable Project 2 application with empty-database initialization and a separate CSV migration path.

## 2. Improve the main interface

**Student request:** Suggest improvements to the system and show a version with the recommended visual style.

**AI response and work:** Implemented sidebar navigation, light FlatLaf controls, consistent page headings, filters, tables, forms, and buttons. Adjusted narrower-window layouts so key controls remain accessible.

**Check:** Reviewed the eight main pages. Current English screenshots are in `verification/english-ui/`.

## 3. Improve features step by step

**Student request:** Apply the suggested improvements one at a time and provide a report of the changes.

**AI response and work:** Corrected course category filtering, filter reset, table-row selection after sorting, and refreshed student options on the enrollment page. Added profile editing and validation, background operations, grade-correction auditing, and schema upgrades. Deletion and audit writes use one transaction.

**Check:** The stage build and GUI/process checks were recorded in `verification/`; the stage suite had 90 JUnit 4 tests. The current English pages were captured separately in `verification/english-ui/`.

## 4. Replace the default window icon

**Student request:** Change the existing window icon.

**AI response and work:** Replaced the Java default icon with a blue student-card icon drawn at multiple sizes, and applied it to the main frame and owned dialogs.

**Check:** Inspected generated dimensions and a native-window capture. Evidence is in `verification/app-icon.png` and `verification/app-icon-native.png`.

## 5. Prevent silent replacement in single-file CSV exports

**Student request:** Check whether a single CSV export overwrites an existing file. Require confirmation consistently and verify first export, confirmed replacement, and cancellation.

**AI response and work:** Found several single-export paths that could overwrite a target. Reused one overwrite-confirmation flow across individual exports, reports, transcripts, and the batch export. Cancellation exits before background writing starts.

**Check:** Twenty-one real-window cases covered seven export entries and three target states. Cancellation preserved the original bytes and modification time.

## 6. Load the report-page student list off the Swing event thread

**Student request:** Check the report student dropdown for database calls on the event thread. Preserve selection, reject outdated refresh results, and recover after loading failures.

**AI response and work:** Moved the read to a background loader. It retains the current list while loading, restores selection by student ID, applies only the newest request, and restores the prior state on failure.

**Check:** Focused Swing checks covered first load, responsiveness during a blocked read, rapid refresh, and recovery after failure.

## 7. Validate award amounts and competition credits by type

**Student request:** Define how blank values, negative numbers, nonnumeric input, and decimals should work for each award/action type, then update add/edit and add JUnit 4 tests.

**AI response and work:** Scholarships accept positive monetary amounts; competition awards accept positive credits; disciplinary actions require a blank amount. Optional amounts may be blank. Supplied values must be greater than zero, numeric, and have at most two decimal places. Wrong units and invalid input are rejected. Add and edit share service-layer validation.

**Check:** Parameterized tests covered Derby and CSV storage, valid and invalid values, and unchanged records after rejected edits.

## 8. Question the difference between batch and single-export confirmation

**Student challenge:** “Why does a batch export ask before overwriting while a single export appears not to? Does cancellation preserve the old file?”

**AI analysis:** The then-current code used the same confirmation method for both. The prompt appears only if the exact target path already exists; batch export checks six paths while single export checks one. The analysis recommended checking the running JAR and selected directory if the observed behavior differed. Existing window checks showed cancelled exports left old files unchanged. No code change was made in this review.

## 9. Address formula-like CSV values

**Student request:** Analyze whether values beginning with `=`, `+`, `-`, or `@` can be interpreted as spreadsheet formulas. Compare preventing execution with retaining original data, then implement the agreed solution.

**AI response and work:** Added two explicit export modes. The Excel-safe mode prefixes potentially executable cells, including full-width variants and leading whitespace/control-character cases; ordinary signed numbers remain numbers. The raw-data mode retains exact values for programmatic interchange. Database values do not change.

**Check and limit:** JUnit tests inspected exported bytes. This did not claim a manual test in every Excel or LibreOffice version.

## 10. Fix semester ordering and trend calculations

**Student challenge:** String ordering can place `2025-2026-1` and `2025-2` incorrectly, turning a rise from 60 to 90 into a false decline.

**AI response and work:** Added a semester parser that compares the starting year and term number. Long and short forms of the same term are grouped for trends without rewriting stored records. Updated grade averages, GPA series, semester lists, charts, and improvement calculations.

**Check:** Parameterized tests covered Derby and CSV with a 60-to-90 example, cross-format ordering, and equivalent semester forms.

## 11. Remove other synchronous GUI reads

**Student challenge:** College/major cascading filters and some chart buttons still queried the database on the Swing event thread, so background statistics could still freeze the window.

**AI response and work:** Audited GUI read paths. Moved cascading-filter snapshots, chart data, dropdown options, form preloads, deletion-impact reads, and audit/history reads to background loaders. Superseded responses are discarded. Chart components are created on the event thread after data arrives.

**Check and limit:** Swing tests simulated slow reads and verified event-thread responsiveness and newest-result behavior. They did not simulate every real Derby contention pattern.

## 12. Protect old CSV files from mid-write failure

**Student challenge:** Confirmation alone does not protect an old file if writing fails halfway through. A batch export might also finish only part of the set.

**AI response and work:** A single export now writes a temporary file in the target directory and replaces the target only after a complete write. Batch export stages all six files, backs up existing targets, then publishes them. Catchable failures trigger rollback; a failed rollback retains backups and reports the location.

**Check and limit:** JUnit tests injected write and publication failures. Abrupt termination between independent file replacements cannot be made absolutely atomic by this approach.

## 13. Count missing gender as missing

**Student challenge:** A blank gender was counted as male because the previous code treated everything except “female” as male.

**AI response and work:** Statistics now distinguish explicit male/female, blank or whitespace-only “not specified,” and unrecognized “unknown” values. New-student gender defaults to blank. Editing a record with an unusual value preserves it unless the user changes it.

**Check:** Parameterized tests covered both storage modes, whitespace, null, unrecognized values, persistence, and updates.

## 14. Reject damaged course-credit CSV input

**Student challenge:** A credit field containing `abc` must not silently become zero and distort calculations. Reading should stop, identify the record, and preserve the source file.

**AI response and work:** CSV course reading now requires a finite positive number. Empty, zero, negative, nonnumeric, NaN, and infinity values fail with the file, logical row number, course ID, and original credit value. Failed reads do not return partial data or overwrite the damaged file.

**Check:** JUnit tests covered those values, preserved bytes and modification time, and confirmed failed Derby migration leaves the target empty.

## 15. Align CSV migration with manual-entry validation

**Student challenge:** The same record could be imported but later rejected by the edit form because migration skipped date, semester, and amount checks.

**AI response and work:** Import now calls the same validation rules for student dates/years, award dates/years/amounts, and semesters. It still accepts the defined older eight-field student layout and valid short semester format. Invalid data is rejected with the file, row, and field identified before business-table writes.

**Check:** Four new JUnit 4 cases were added; the later complete build passed 114 tests. A transient Windows file-replacement failure during an earlier attempt was recorded and resolved by rerunning.

## 16. Translate the deliverable to English

**Student request:** Replace Chinese in the runtime interface, sample data, and submitted documentation with English for an English-taught course. Translate earlier Chinese questions where practical, while leaving historical Chinese Git commit messages unchanged. The student will preview and submit personally.

**AI response and work:** Localized GUI/CUI text, validation and export messages, CSV headers and sample rows, and the submitted Markdown documents. Introduced schema version 4 so existing Derby award/action type values can move to English. The preview launcher uses a separate English database, preserving the earlier local database. This log translates the meaning of earlier requests and does not rewrite Git history.

**Check:** The current verification result is recorded in the technical change report and Maven/Surefire output. No Git commit or push was performed by the AI.
