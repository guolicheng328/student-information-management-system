# 数据库配置与使用

本项目使用 Apache Derby 10.17.1.0 Embedded，通过 JDBC 在 Java 进程内运行。无需安装数据库服务器或启动服务，驱动由 Maven 下载并打包。要求 JDK 21 或以上。

## 构建和首次运行

在包含 pom.xml 的项目目录执行：

```powershell
mvn clean package
java -jar target/student-information-system.jar init
java -jar target/student-information-system.jar migrate sample-csv
java -jar target/student-information-system.jar
```

init 只初始化空数据库；migrate 向空库导入仓库中的演示 CSV；最后一条打开已有 GUI。也可用 demo 代替 migrate 生成原项目演示数据，二者任选其一。已有数据时不会覆盖或重复导入。

运行数据默认位于启动工作目录的 `data/derby-integrated/`，不提交 GitHub。仓库保存代码与建表脚本；队友拉取后会在自己的机器上自动建立独立数据库，GitHub 不会实时同步双方新增的数据库记录。

## 表与约束

| 表 | 主键 | 主要字段及关联 |
|---|---|---|
| students | student_id | 姓名、性别、专业、班级、学院、电话、入学年 |
| courses | course_id | 名称、教师、学分、类别、学院、课表文本、学期 |
| grades | student_id + course_id + semester | score；关联学生与课程，取值 0～100 |
| enrollments | student_id + course_id + semester | completed；关联学生与课程 |
| delete_log | 自动生成 audit_id | 被删学生学号、姓名、原因、时间，删除学生后仍保留 |
| sims_schema | version | 数据结构版本，当前为 1 |

建表脚本在 `src/main/resources/db/schema-v1.sql`。重复打开不会重建或清空数据；未知现有表或不支持的结构版本会拒绝打开。

## Java 对接

GUI/CUI 继续通过原 Services 调用业务；DAO 接口签名保持。新增实现位于 `com.sims.dao.jdbc`。

```java
try (Services services = new Services(DaoFactory.derby(Path.of("data/my-db")))) {
    services.studentService().addStudent("2026001", "林晓", "女", "软件工程",
            "2601", "信息学院", "", "2026");
    var students = services.studentService().search("林");
    services.studentService().deleteStudent("2026001", "测试清理");
}
```

示例需导入 `com.sims.service.Services`、`com.sims.dao.DaoFactory` 和 `java.nio.file.Path`。上述操作会真实写入示例数据库。应用中共用一个工厂/服务实例，在退出时关闭；不要每次点击按钮都新建或 shutdown 数据库。

Factory 的 transaction 接口将多个 DAO 操作放在同一事务。嵌套操作共用外层事务，内部写入失败后，即便被捕获，外层也不允许部分提交。SQL 值使用 PreparedStatement 参数绑定。

## CSV 模式与迁移

```powershell
java -jar target/student-information-system.jar cui
java "-Dsims.storage=derby" -jar target/student-information-system.jar cui
java "-Dsims.storage=file" -jar target/student-information-system.jar demo
```

默认 CUI 读写 `data/*.csv`，支持 A1 的文件持久化要求。CSV 与 Derby 是两个独立存储，不会自动双向同步。

迁移要求 UTF-8、竖线分隔、准确表头；students、courses、enrollments、grades 四份文件必须存在，delete_log 可缺省。检查列数、重复键、枚举、有限数值及数据库外键，失败整体回滚。目标必须为空，原文件保持原样。

## 自定义位置与排查

参数放在 -jar 前，PowerShell 中建议使用双引号：

```powershell
java "-Dsims.db=data/another-db" -jar target/student-information-system.jar init
java "-Dsims.data.dir=other-csv" -jar target/student-information-system.jar cui
java "-Dsims.debug=true" -jar target/student-information-system.jar init
```

同一数据库不能被另一个 Java 进程同时打开。目录需要读写权限；备份前关闭程序并复制整个数据库目录。早期 `edu.cjlu.sims` 草案的数据库结构与本版本不同，不直接混用。
