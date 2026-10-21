# 第二部分架构与第一部分衔接

更新：2026-10-21。本文说明实际实现，不是学生独立反思。

## 基础与演进

本轮基线是用户提供的 `student-information-management-system-project-1`，不是之前四模块的数据库草案。原件未改动，接收时文件的 SHA256 见 `project-1-source-sha256.json`。独立 Git 仓库的第一笔提交保存收到的源码、测试和样例文件；后续提交才添加数据库与界面改造。导入提交由 AI 执行，不能据此推断学生的个人贡献。

保留第一部分的 Person/Student 继承关系、Course、Grade、Enrollment、RewardPunishment、ClassInfo、GroupStats，保留五分制 GPA、学分加权 GPA、算术平均分、手动已修状态、按学院→专业→班级筛选，以及 CUI 的六个业务模块。GUI 在此基础上增加完整的 Derby 数据访问与原版本升级、事务审计、异步操作和统一界面。

## 分层

```mermaid
flowchart TB
  App[App 启动与生命周期] --> GUI[Swing MainFrame 及八个页面]
  App --> CUI[ConsoleApp 保留命令行]
  GUI --> Services[Services 服务装配]
  CUI --> Services
  Services --> Business[学生 课程 成绩 选课 奖惩 班级 报表服务]
  Business --> Contracts[DAO 接口]
  Contracts --> JDBC[JDBC DAO]
  Contracts --> File[File DAO]
  JDBC --> Derby[DerbyDatabase 事务与自动升级]
  Derby --> DB[(Apache Derby Embedded)]
  File --> CSV[第一部分 CSV 文件]
```

UI 不使用 SQL 或 JDBC Connection。Services 统一装配业务依赖；DaoFactory 选择文件/Derby 实现。默认 GUI 使用 Derby，默认 CUI 使用文件；可显式用 `-Dsims.storage=derby` 运行 CUI，以便验证同一业务的存储切换。

## 设计模式及实际用途

| 模式 | 类与用途 |
|---|---|
| DAO 与工厂 | StudentDao 等接口隔离存储，DaoFactory 装配 File/JDBC 实现，让第一部分业务继续运行 |
| 策略 | GpaPolicy/FivePointGpaPolicy 隔离绩点折算政策，GradeService 和 ReportService 复用同一政策 |
| 模板方法 | AbstractJdbcDao 固定参数化查询、upsert、update-only、批量替换流程，具体 DAO 只映射列与实体；AbstractFileDao 统一文件读写 |

以上模式均有代码用途；不为数量额外引入 Observer/Mediator。MainFrame 负责导航，业务服务负责规则，DAO 负责存储；这是分层结构，不将其误称为已经完整实现所有 MVC 细节。

## 核心类图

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
    +classInfoService() ClassInfoService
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
    #read(ResultSet) Student
    #values(Student) Object[]
  }
  class AbstractJdbcDao {
    <<abstract>>
    #DerbyDatabase db
    +save(Object)
    +update(Object) boolean
    +saveAll(List)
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
  Services o-- DaoFactory
  StudentService --> StudentDao
  StudentDao <|.. JdbcStudentDao
  AbstractJdbcDao <|-- JdbcStudentDao
  AbstractJdbcDao --> DerbyDatabase
  Student "1" --> "0..*" Grade : studentId
  Student "1" --> "0..*" Enrollment : studentId
  Student "1" --> "0..*" RewardPunishment : studentId
  Course "1" --> "0..*" Grade : courseId
  Course "1" --> "0..*" Enrollment : courseId
```

图是核心类视图，完整学生字段仍以 Student.java 为准。ClassInfo 通过班级名称与 Student 的班级字符串匹配名单；保留第一部分语义，没有将二者虚构成数据库外键关系。课程仍是一条带学期的 Course，没有新增 CourseOffering 模型。

## 数据库与事务

- `schema-v1.sql`：学生、课程、成绩、选课、删除日志及版本表。
- `schema-v2.sql`：新增成绩更正日志，保留旧数据。
- `schema-v3.sql`：为学生新增四列，并创建班级与奖惩表。全新数据库顺序执行三个脚本，旧 v1/v2 自动升级；拒绝覆盖不属于本系统或未知高版本的数据库。
- 学生删除事务依次删除成绩、选课、奖惩与学生，追加删除日志；其中一步失败全部回滚。成绩更正与更正日志也在一个事务中。
- 审计日志保留原编号和真实时间，不设置会阻止历史保留的学生外键，不伪造操作人。
- 保留第一部分 `update` 返回 false 的“只更新已有记录”契约，JDBC 实现不会通过 update 意外插入新记录。

## 业务保护

已有关联成绩或选课的课程不能修改学分、类别、学期，防止历史 GPA 和学分发生隐式变化；名称、老师、学院、课表可以更正。GUI 修改成绩要求原因，原分、新分、原因与时间持久化。GUI 新增成绩遇到已有记录会提示使用更正入口；CUI 保留原接口并使用默认审计说明。

八个 GUI 页面保留所有原功能；主要表格、仪表盘和统计读取使用 SwingWorker，丢弃旧查询结果；新增/编辑表单在事件线程读取输入，后台保存，失败保留表单。确认后的删除、选课状态变更及三类报表导出也使用后台任务。部分下拉选项与图表弹窗的数据准备仍执行短同步操作；尚未验证大规模数据的性能上限。


## 输入校验与界面任务

ProfileRules验证新建/编辑时填写的出生日期、四位入学年份、奖惩日期与连续学年，空值仍允许；不强制联系方式为大陆11位手机号。FieldValidationException只包含字段名与业务消息，不依赖Swing。UiKit在错误时保留输入、标记并聚焦对应字段。

UiKit.run负责确认后的后台变更和导出，进入时冻结当前视图控件并显示处理中，重复派发直接拒绝；成功/失败都恢复控件原状态。完成后才刷新模型，避免把需要选中记录的按钮错误恢复为可用。筛选读取继续由Loader忽略旧查询结果。所有后台任务的参数均在界面线程先取快照。
