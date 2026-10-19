# 学生信息管理系统数据库整合版

本项目在队友提供的 `com.sims` 系统上接入 Apache Derby Embedded，保留原有四个 Swing 标签页、CUI、DAO 接口和五分制绩点算法。具体变化见 [原版与整合版对比](docs/changes.md)。

数据库驱动由 Maven 自动打包，首次打开自动建表，无需启动数据库服务。JDK 要求为 21 或以上；已在本机 JDK 25 验证。开发日志、两人贡献和学生独立反思仍需按课程要求维护。

## 启动

本机已构建好 JAR；从 GitHub 下载源码后，先按下文构建。进入本目录，双击 `start-gui.cmd` 打开 GUI，或执行：

```powershell
java -jar target/student-information-system.jar
```

默认 GUI 使用 Derby，数据保存在启动工作目录的 `data/derby-integrated/`。演示 CSV 含 6 名学生、10 门课程、60 条选课、48 条成绩。本机已执行迁移；GitHub 不包含本机数据库文件，新下载的副本首次可使用下文 migrate 命令导入。后续启动不会自动补回删除的数据。

Assignment 1 的 CUI 使用原 CSV 实现：

```powershell
java -jar target/student-information-system.jar cui
```

该模式的数据独立保存在 `data/*.csv`。可用 `start-cui.cmd` 启动。空目录不会自动填演示数据；需要演示数据时先执行：

```powershell
java "-Dsims.storage=file" -jar target/student-information-system.jar demo
```

## 编译与测试

在包含 pom.xml 的项目目录执行：

```powershell
mvn clean package
```

测试：`mvn test`。当前作业工作区也可在上级目录执行 `mvn -f integrated-system/pom.xml test`。首次构建需要网络下载 Maven 依赖。

当前共 26 个 JUnit 4 测试：队友原有 10 个，新增 Derby 集成测试 16 个，均已通过。实际打包程序还通过了独立进程的新增、查询、删除、持久化和 CSV 迁移检查。

## 初始化与迁移

以下命令在本目录执行：

```powershell
# 只建立空存储，不自动塞入演示数据
java -jar target/student-information-system.jar init

# 仅向全空数据库导入原 CSV，已有数据会拒绝，不覆盖
java -jar target/student-information-system.jar migrate sample-csv

# 向全空数据库生成原项目演示数据
java -jar target/student-information-system.jar demo
```

上述迁移已对当前默认数据库执行过，再执行会明确拒绝重复导入。新建其他测试数据库可使用自定义目录：

```powershell
java "-Dsims.db=data/another-demo-db" -jar target/student-information-system.jar migrate sample-csv
```

其他参数必须放在 `-jar` 前：`-Dsims.storage=derby` 或 `file` 覆盖存储模式；`-Dsims.data.dir=目录` 指定 CSV 目录；`-Dsims.debug=true` 输出排查堆栈。`help` 查看完整用法。

## 本轮保留的业务规则

- 删除学生仍需填写原因，并删除其成绩、选课，同时保留审计记录；整套 Derby 操作现在属于一个事务，审计写入失败也会完整回滚。
- 成绩与选课分别按“学生+课程+学期”唯一。成绩录入仍只要求学生和课程存在，与队友已有测试及界面一致。
- 五分制绩点、算术平均分、按手工完成标记统计选课学分等沿用原项目；不宣称为学校官方制度。
- `save` 仍是新增或更新；`saveAll` 仍是全量替换，替换失败会回滚。有外键引用的父记录不能绕过业务层直接删除。
- 旧 CSV 原样保留。迁移严格检查表头、列数、重复键、有限数值和数据库关联，不能静默跳过坏行。

这与早期数据库草案的“停用代替删除、四分制示例”不同，是为了与队友实际代码兼容；本轮没有把早期草案规则强行套入现有界面。

## 交接文件

- [数据库配置与使用](docs/database.md)：表结构、Java 接口、事务和迁移。
- [原版与整合版对比](docs/changes.md)：哪些能力新增，哪些规则保留。
- [测试与验证记录](docs/testing.md)：真实构建、测试及进程检查。
- [原项目 README](UPSTREAM-README.md)：保留的原始说明，版本、存储方式等以本说明为准。

GUI 的四个标签页已在 Derby 数据源下离屏渲染并人工检查。尚未逐个自动操作所有弹窗和图表，不能将本次检查等同于完整 GUI 验收。此目录也不是已经完成的课程提交包，仍需最终 UML、报告、学生反思、贡献、真实 GitHub 协作记录和演示视频。
