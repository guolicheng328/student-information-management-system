# Student Information Management System — Project 2

This project extends the same Student Information Management System from Project 1. It retains the six modules—students, courses, grades, enrollments, awards and disciplinary actions, and classes—and adds a Swing GUI backed by Apache Derby Embedded through JDBC. The Project 1 source folder remains separate.

## Quick preview

Double-click **`preview-project2.cmd`**. The launcher opens an English-language preview with a separate Derby database at `data/derby-english-preview/`. On first launch it imports `sample-csv/`: 90 students, 10 courses, 900 enrollments, 854 grades, 9 classes, and 7 award/action records. Later launches reuse the same data and do not overwrite it. The original `data/derby-project2/` database is left untouched.

The [students-page preview](verification/english-ui/students.png) and the other screenshots in `verification/english-ui/` show all eight English pages before launch.

JDK 21 or newer is required. A local delivery may include `target/student-information-system.jar`; a GitHub checkout does not include build outputs, so run `mvn clean package` first. The preview launcher builds the JAR automatically if it is missing. Maven resolves the dependencies; no separate database service or manual JAR installation is needed. Close one instance before opening another instance on the same Derby database.

`start-gui.cmd` opens the default database without importing sample data. `start-cui.cmd` opens the console application with CSV storage by default.

## Build and run

Open a terminal in this folder:

```powershell
mvn clean package
mvn test
java '-Dsims.db=data/derby-english-preview' -jar target/student-information-system.jar preview
java -jar target/student-information-system.jar gui
java -jar target/student-information-system.jar cui
```

Additional commands:

```powershell
java -jar target/student-information-system.jar init
java -jar target/student-information-system.jar migrate sample-csv
java '-Dsims.db=data/video-demo-db' -jar target/student-information-system.jar preview
java '-Dsims.storage=derby' -jar target/student-information-system.jar cui
```

Put JVM `-D` options before `-jar`. `init` creates an empty database; `migrate` imports a CSV directory into an empty Derby database. Migration rejects invalid headers, values, duplicate keys, and broken relationships before committing. All new storage starts empty unless `preview` or `demo` explicitly adds sample records.

## What Project 2 adds

| Project 1 | Project 2 |
|---|---|
| Console UI and pipe-delimited CSV files | Eight Swing pages with a sidebar, filters, forms, charts, and exports |
| Six business modules | JDBC DAOs for all six modules, backed by embedded Derby |
| Student profile fields | Full mapping of all 12 student fields, including ethnicity, political status, birth date, and enrollment status |
| Grade entry and editing | Audited grade corrections with reason, previous/new score, timestamp, and transaction rollback |
| Five-point GPA and credit statistics | Dashboard, student transcript, group statistics, and semester trends |
| File persistence | Automatic schema upgrades through version 4 and explicit CSV migration |

The GUI reads through services and DAOs. Read-heavy filters, chart queries, and report lists load in the background so the Swing event thread remains responsive. Course credits, semester order, student dates, and type-specific award amounts use shared validation rules. CSV exports confirm replacement of existing files, stage output in temporary files, and offer an Excel-safe formula handling mode or an unchanged raw-data mode. A batch export backs up existing targets before publishing.

The sample records, runtime labels, validation messages, report headings, and CSV headers are in English. The isolated preview database keeps earlier data available separately. Existing Chinese Git commit messages have not been rewritten.

## Verification and technical material

The project uses JUnit 4.13.2. The suite covers database CRUD and transactions, CSV migration, validation, export safety, semester ordering, and Swing background-loading behavior. Earlier verification evidence is in `verification/`; the current English build should be checked with `mvn clean package`.

- [Architecture and data flow](docs/architecture-project2.md)
- [AI-assisted development record](docs/ai-usage-log.md)
- [Five-minute demonstration outline](docs/demo-outline.md)
- [Technical change report](reports/technical-change-report.md)
- [Build record](verification/build-commands.md)

The [GitHub repository](https://github.com/guolicheng328/student-information-management-system) contains the source and Git history. Runtime databases, build outputs, and temporary exports are excluded from version control.
