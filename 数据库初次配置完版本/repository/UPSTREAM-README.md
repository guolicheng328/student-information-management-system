# 学生信息管理系统 Student Information Management System

COMP603/ENSE600 Program Design & Construction（CJLU 2026）· 选题：学生信息管理系统（Category A）

一个标准 Maven 项目，采用 **分层架构（UI → Service → DAO → File）** 的 Java 应用，同时提供 **Swing GUI** 与 **CUI 控制台** 两套界面（覆盖 Project 1 的 1.3 Software CUI Implementation，并为 Project 2 的 GUI 阶段打底）。

---

## 1. 功能模块（对应需求分组）

| 模块 | 功能 |
| --- | --- |
| **学生管理** | 基础信息（姓名、学号、性别、专业、班级、学院、联系方式、入学年份）；增加学生信息（学号唯一校验）；删除学生信息（**必须填写删除原因/判定**，如转学、退学、毕业，并级联删除成绩与选课记录，写入审计日志 data/delete_log.csv） |
| **成绩管理** | 学期维度成绩明细；成绩绩点/学分折算（百分制→绩点→学分绩点→GPA）；**成绩柱状图**（各科成绩）；**学期对比**（个人 vs 全体各学期均分）；**成绩总体涨幅**（末学期均分−首学期均分）；**变化折线图** |
| **课程管理** | 课程明细与总体概览（课程名称、授课老师、学分、上课日期、课程类别必修/选修、授课学院）；**学期课表**（按学期编号查看当前学期课程明细）；新增/删除课程 |
| **学生课程** | 总体概览（已修/未修学分，必修/选修分列）；**学分总体安排表**（类别×已修/未修/计划学分）；学分完成率；选课登记与已修/未修切换 |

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
    │   ├── model/              # 模型层：Person(抽象) → Student、Course、Grade、Enrollment、DeleteRecord、CreditStats
    │   ├── dao/                # 数据访问层：接口 + DaoFactory（工厂/单例）
    │   │   └── impl/           # FileXxxDao（CSV 文件持久化，AbstractFileDao 模板方法）
    │   ├── service/            # 业务层：StudentService、CourseService、GradeService、
    │   │                       #   EnrollmentService、GpaPolicy(接口)+FivePointGpaPolicy(策略)、DataInitializer
    │   └── ui/
    │       ├── gui/            # Swing：MainFrame（4 个标签页）+ chart（自绘柱状图/折线图）
    │       └── cui/            # 控制台：ConsoleApp（1.3 CUI 实现）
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

首次运行自动写入演示数据（6 名学生、10 门课程、三个学期成绩），开箱即用。
数据持久化于运行目录 `data/` 下：`students.csv`、`courses.csv`、`grades.csv`、`enrollments.csv`、`delete_log.csv`（UTF-8，竖线分隔，含表头，可直接用 Excel 打开核对）。

---

## 4. 验证情况

- `mvn test`：10 个 JUnit 用例全部通过（GpaPolicyTest 3 个、ServiceTest 7 个）。
- CUI 冒烟：学生课程学分概览、成绩明细等流程正常，非法输入有提示、任意层级可返回/退出。
- GUI（Xvfb 实测截图）：学生管理 / 成绩管理 / 课程管理 / 学生课程四个标签页渲染正常；
  成绩柱状图、变化折线图弹窗数据与表内数据一致（张伟：GPA 3.41、三学期均分 86 → 83.25 → 86、涨幅 +0）。

---

## 5. 下一步（Project 2 衔接点）

- 数据层替换为 **Apache Derby Embedded + JDBC（DAO 实现类）**，`DaoFactory` 一行切换；
- 补充设计模式（Observer 刷新联动、Mediator 等）与更多 JUnit 用例（≥5 覆盖数据库操作）；
- 初始化 Git 仓库，按功能增量提交（Project 2 评分项）。
