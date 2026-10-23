# Historical build and verification record

The following entries describe earlier checks performed during Project 2 development. They are historical evidence, not a claim that those commands were rerun for the current English localization.

1. On 21 October 2026, an offline Maven package built successfully with 72 JUnit 4 tests after the first integration. Eight-page GUI checks and seven independent-process checks were recorded in `verification/`.
2. After the initial optimization on the same date, a later offline package passed 90 JUnit 4 tests. The earlier 72-test log is retained as a stage record.
3. Subsequent feature and defect fixes increased the suite to 114 JUnit 4 tests before localization. The technical report and AI development record describe those changes.
4. A standard source build uses `mvn clean package`; offline `-o` was only used for a local environment with cached dependencies. JDK 21 or newer is required. Maven supplies the dependencies; Derby runs embedded.

## Current English localization verification (23 October 2026)

`mvn -q package` completed with 115 JUnit 4 tests, zero failures, zero errors, and zero skipped cases across 16 test suites. The current Surefire XML files are generated under `target/surefire-reports/`. A Windows sandbox run failed to replace temporary test files; rerunning with normal file permissions passed without changing the implementation.

The real-window GUI smoke check passed eight pages, six-module creation/editing, validation recovery, grade auditing, and Derby restart. The extended GUI regression passed filtering, sorting, edit, delete/cancel, and export flows. Seven CSV export entries passed 21 first-export, confirmed-overwrite, and cancelled-overwrite checks. Four report-student dropdown checks passed, including responsiveness and failure recovery. Seven independent-process checks passed using an isolated database. Screenshots from the current interface are under `verification/english-ui/`; additional current check images are under `verification/ui/`, `verification/ui-regression/`, and `verification/csv-overwrite/`.
