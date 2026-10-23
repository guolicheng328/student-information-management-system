# Project 2 architecture and continuity with Project 1

The Project 2 baseline is the Project 1 folder supplied on 21 October 2026. Its source files remain unchanged. Project 2 retains the original Person/Student inheritance model, six business modules, five-point GPA calculation, college → major → class filtering, and console interface. It adds the Swing application, Derby persistence, audits, exports, and background GUI operations.

## Layers and responsibilities

```mermaid
flowchart TB
  App[App startup and lifecycle] --> GUI[Swing MainFrame and eight pages]
  App --> CUI[ConsoleApp]
  GUI --> Services[Business services]
  CUI --> Services
  Services --> DAO[DAO interfaces and DaoFactory]
  DAO --> JDBC[JDBC implementations]
  DAO --> File[CSV implementations]
  JDBC --> Derby[DerbyDatabase transactions and migrations]
  Derby --> DB[(Apache Derby Embedded)]
  File --> CSV[(Pipe-delimited CSV files)]
```

The GUI does not execute SQL directly. `Services` assembles business operations, and `DaoFactory` selects JDBC or file implementations. The GUI defaults to Derby; the CUI defaults to files. Set `-Dsims.storage=derby` to run the CUI against Derby.

The DAO/factory combination isolates persistence. `GpaPolicy` and `FivePointGpaPolicy` apply the strategy pattern to grade-point conversion. `AbstractJdbcDao` and `AbstractFileDao` provide shared template operations for queries, updates, and file handling. These patterns serve concrete reuse and testability rather than a count target.

## Core class model

```mermaid
classDiagram
  class Person {
    <<abstract>>
    -String id
    -String name
    +getId() String
    +getName() String
  }
  class Student {
    -String ethnicity
    -String politicalStatus
    -String birthDate
    -String enrollmentStatus
    +getClassName() String
    +setEthnicity(String)
  }
  class Services {
    -DaoFactory factory
    +studentService() StudentService
    +gradeService() GradeService
    +rewardPunishmentService() RewardPunishmentService
    +transaction(Supplier)
    +close()
  }
  class StudentService {
    -StudentDao studentDao
    +addStudent(...) Student
    +updateStudent(...) Student
    +deleteStudent(String,String)
    +filterByGroup(String,String,String) List
  }
  class StudentDao {
    <<interface>>
    +findAll() List
    +findById(String) Optional
    +save(Student)
    +update(Student) boolean
    +delete(String)
  }
  class JdbcStudentDao {
    +findById(String) Optional
    +search(String) List
  }
  class DerbyDatabase {
    -Connection connection
    +query(String,RowReader,Object[]) List
    +execute(String,Object[]) int
    +transaction(Supplier)
    +close()
  }
  Person <|-- Student
  Services *-- StudentService
  StudentService --> StudentDao
  StudentDao <|.. JdbcStudentDao
  JdbcStudentDao --> DerbyDatabase
  Student "1" --> "0..*" Grade : studentId
  Student "1" --> "0..*" Enrollment : studentId
  Student "1" --> "0..*" RewardPunishment : studentId
  Course "1" --> "0..*" Grade : courseId
  Course "1" --> "0..*" Enrollment : courseId
```

`ClassInfo` matches students by class name, following the original model; it is not represented as a database foreign key. A `Course` includes its semester; there is no separate course-offering entity.

## Persistence and business rules

- `schema-v1.sql` creates students, courses, grades, enrollments, deletion history, and schema metadata.
- `schema-v2.sql` adds grade correction history.
- `schema-v3.sql` adds extended student fields, classes, and award/action records.
- `schema-v4.sql` updates award/action types to English while preserving existing records. Opening an older supported database upgrades it automatically. Unknown schemas and higher versions are rejected.
- Student deletion removes related grades, enrollments, and award/action records and appends a deletion audit within one transaction. Grade correction and its audit are also one transaction.
- Courses with related grades or enrollments cannot change credits, category, or semester. This protects historical GPA and credit totals. Names, instructors, colleges, and schedules can be corrected.
- `ProfileRules` validates supplied birth dates, admission years, award dates, academic years, and type-specific amounts; optional fields may remain blank. `SemesterRules` orders both long and short semester formats by actual year and term.
- CSV migration applies the same core validation before database writes. CSV export stages complete files before replacement and provides overwrite confirmation. Raw exports retain field values; the Excel-safe option changes risky formula-like cells.

Read-heavy GUI actions use background workers. Results from superseded requests are discarded, and failed loads restore the prior selection and control state. Form values are captured on the event thread, then saved in the background where appropriate. This design was tested with JUnit and Swing-specific checks; it is not a guarantee of performance for every dataset size.
