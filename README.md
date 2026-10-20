# 学生信息管理系统 Student Information Management System

COMP603/ENSE600 Program Design & Construction（CJLU 2026）· 选题：学生信息管理系统（Category A）

一个标准 Maven 项目，采用 **分层架构（UI → Service → DAO → File）** 的 Java 应用，同时提供 **Swing GUI** 与 **CUI 控制台** 两套界面（覆盖 Project 1 的 1.3 Software CUI Implementation，并为 Project 2 的 GUI 阶段打底）。

---

## 1. 功能模块（对应需求分组）

| 模块 | 功能 |
| --- | --- |
| **学生管理** | 学生基础信息（学号、姓名、性别、民族、政治面貌、出生日期、专业、班级、学院、联系方式、入学年份、学籍状态）；增加/修改/删除学生（删除需原因 + 审计日志）；**按 学院→专业→班级 级联下拉查询** |
| **成绩管理** | 成绩明细、绩点/学分折算；录入/修改/删除成绩；**按 学院/专业/班级 + 学期 查询**；学期对比、成绩总体涨幅、绩点折算表 |
| **课程管理** | 课程明细、学期课表、新增/修改/删除课程；**按 授课学院 + 学期 查询** |
| **学生课程** | 选课登记、切换已修/未修、取消选课、学分统计；**按 学院/专业/班级 + 学期 查询选课** |
| **奖惩信息** | 处分 / 奖学金 / 竞赛获奖 三类记录的增删改查；**按 学院/专业/班级 + 类型/学年 查询** |
| **班级概览** | 按班级查看班主任 / 辅导员 / 联系电话，并列出该班学生名单（学号 / 姓名 / 性别 / 联系方式） |

> 说明：上表为 **Project 1 的 CUI 功能**。GUI（仪表盘、报表与导出、数据浏览等）属于 Project 2，相关 Swing 面板代码已存在，但 Project 1 报告与实现以 CUI 为准。搜索统一采用「编号选择菜单（级联下拉）」，不再使用打字搜索。

### 绩点折算规则（五分制）
```
[90,100] → 4.0 + (score-90)/10      [80,90) → 3.0 + (score-80)/10
[70,80)  → 2.0 + (score-70)/10      [60,70) → 1.0 + (score-60)/10
<60 → 0.0
GPA = Σ(绩点×学分) / Σ(学分)（仅统计有成绩的课程）
```

---

## 2. 项目结构（分层架构）

```
student-information-system/
├── pom.xml                     # Maven 配置（Java 11，零外部运行依赖）
└── src/
    ├── main/java/com/sims/
    │   ├── App.java            # 入口：GUI（默认）/ cui 参数启动控制台
    │   ├── model/              # 模型层：Person(抽象) → Student、Course、Grade、Enrollment、DeleteRecord、CreditStats、GroupStats、RewardPunishment、ClassInfo
    │   ├── dao/                # 数据访问层：接口（含 update，补全 CRUD）+ DaoFactory（工厂/单例）
    │   │   └── impl/           # FileXxxDao（CSV 文件持久化，AbstractFileDao 模板方法）
    │   ├── service/            # 业务层：StudentService、CourseService、GradeService、EnrollmentService、
    │   │                       #   RewardPunishmentService、ClassInfoService、ReportService(报表/导出)、
    │   │                       #   GpaPolicy(接口)+FivePointGpaPolicy(策略)、DataInitializer
    │   ├── util/               # CsvUtil、DataDir、CsvExporter(导出)
    │   └── ui/
    │       ├── gui/            # Swing：MainFrame（7 个标签页）+ chart（柱状图/折线图/饼图）  —— Project 2
    │       │   └── panel/      # Dashboard、Student、Grade、Course、Enrollment、Report、DataBrowse
    │       └── cui/            # 控制台：ConsoleApp（Project 1 · 1.3 CUI 实现，级联下拉查询）
    └── test/java/com/sims/     # JUnit 4：10 个用例（GPA 折算、增删校验、级联删除、学分统计等）
```

设计要点：接口抽象（`GpaPolicy`、各 `XxxDao`）、抽象类（`Person`、`AbstractFileDao`）、继承多态（`Student extends Person`）、DAO/策略/工厂/单例模式、SOLID（依赖倒置——换 Derby 只需改 `DaoFactory`）、面向接口编程。

---

## 3. 构建与运行（无需任何手动配置）

环境要求：JDK 11+、Maven 3.6+。

```bash
# 1) 编译 + 测试
mvn test

# 2) 打包可运行 jar
mvn -DskipTests package

# 3) 运行 GUI（默认）
java -jar target/student-information-system-1.0.0.jar
# 或：mvn exec:java

# 4) 运行 CUI 控制台（1.3）
java -jar target/student-information-system-1.0.0.jar cui
```

首次运行自动写入演示数据（6 名学生、10 门课程、3 个班级、3 条奖惩记录、三个学期成绩），开箱即用。
数据持久化于运行目录 `data/` 下：`students.csv`、`classes.csv`、`courses.csv`、`grades.csv`、`enrollments.csv`、`reward_punishments.csv`、`delete_log.csv`（UTF-8，竖线分隔，含表头，可直接用 Excel 打开核对）。

---

## 4. 验证情况

- `mvn test`：10 个 JUnit 用例全部通过（GpaPolicyTest 3 个、ServiceTest 7 个）。
- CUI 冒烟：学生课程学分概览、成绩明细等流程正常，非法输入有提示、任意层级可返回/退出。
- GUI：仪表盘 / 学生管理 / 成绩管理 / 课程管理 / 学生课程 / 报表与导出 / 数据浏览七个标签页渲染正常；
  成绩柱状图、变化折线图弹窗数据与表内数据一致（张伟：GPA 3.41、三学期均分 86 → 83.25 → 86、涨幅 +0）。

---

## 5. 下一步（Project 2 衔接点）

- Project 1 已完成 CUI + File I/O 持久化，**不涉及数据库**。Project 2 再接入 Apache Derby Embedded + JDBC：DAO 接口已抽象（含 `update`），届时实现各 `XxxDao` 的 JDBC 版并在 `DaoFactory` 中切换即可，上层 Service/UI 无需改动（依赖倒置）；
- 补充设计模式（Observer 刷新联动、Mediator 等）与更多 JUnit 用例（≥5 覆盖数据库操作与 update）；
- 登录界面与多用户角色权限（管理员/教师/学生）作为后续加分项；
- 初始化 Git 仓库，按功能增量提交（Project 2 评分项）。
