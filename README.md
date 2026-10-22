# 学生信息管理系统 Assignment 2

本项目直接扩展用户于2026-10-21提供的第一部分代码，完整保留学生、课程、成绩、选课、奖惩、班级六个业务模块，以及仪表盘与报表。接入之前已确认的侧栏界面与 Derby 配置，并适配第一部分新增的字段和功能。第一部分原件保持不变。

## 先看效果

**双击本文件夹中的 `预览第二部分.cmd`。** 首次启动会自动创建 Derby 并从 `sample-csv/` 导入第一部分提供的数据：90名学生、10门课程、900条选课、854条成绩、9个班级和7条奖惩。之后使用同一个数据库，**不会重复导入或覆盖已有数据**。全部修改都保存到本项目 `data/derby-project2/`，不会回写第一部分附件。

运行环境为 **JDK 21 或更新版本**。本地交付文件夹包含打包好的 `target/student-information-system.jar`，已有JAR时运行无需Maven。从GitHub下载的是源码，`target/`不纳入版本控制，请先执行`mvn clean package`；启动脚本在JAR不存在时也会尝试Maven构建。首次构建需要下载依赖，数据库会自动初始化，无需手动添加JAR、启动数据库服务或建表。

`start-gui.cmd` 启动普通界面，只创建空库，不填充样例；已有预览数据时可直接继续使用。`start-cui.cmd` 保留 CUI，默认使用独立 CSV 数据目录。关闭程序后重开，数据仍保留。请不要同时打开两个进程访问同一 Derby Embedded 数据库。

## 构建与命令

在当前文件夹打开终端：

```powershell
mvn clean package
mvn test
java -jar target/student-information-system.jar preview
java -jar target/student-information-system.jar gui
java -jar target/student-information-system.jar cui
```

可选命令：

```powershell
# 建空库；无需启动数据库服务
java -jar target/student-information-system.jar init
# 明确将指定第一部分CSV目录导入全空目标库
java -jar target/student-information-system.jar migrate sample-csv
# 用单独的演示库；不会影响默认数据库
java -Dsims.db=data/video-db -jar target/student-information-system.jar preview
# 用CUI验证同一Derby业务
java -Dsims.storage=derby -jar target/student-information-system.jar cui
```

`-Dsims.db`、`-Dsims.storage` 等 JVM 选项放在 `-jar` 前。数据迁移拒绝已有数据、非法表头/字段数、重复主键或无效关联；整体失败时回滚。正常界面启动不依赖样例数据，删除 `sample-csv` 后仍可创建空库进行新增。

## 本轮优化

- CSV迁移与手动新增、编辑复用出生日期、入学年份、奖惩日期、学年、金额/学分和学期校验；有效简写学期继续接受，省略单位的有效金额按奖惩类型规范保存，无效记录会指明文件和记录位置。见[CSV迁移校验一致性修正](reports/CSV迁移校验一致性修正-2026-10-22.md)。
- 课程CSV学分无效时立即停止读取，显示课程编号和记录位置，保留原文件；迁移到Derby时也会指出错误学分。见[课程CSV学分异常读取修正](reports/课程CSV学分异常读取修正-2026-10-22.md)。
- 学生性别统计明确区分“男、女、未填写、未知”，新增学生时性别默认留空，筛选可查看缺失或异常值；详情见[性别统计缺失值修正](reports/性别统计缺失值修正-2026-10-22.md)。
- CSV 导出先写同目录临时文件，完整写入后再替换目标；六表批量导出先全部暂存并备份旧文件，可捕获的发布失败会回退已替换文件。验证与限制见[CSV导出中途失败保护改动说明](reports/CSV导出中途失败保护改动说明-2026-10-22.md)。
- 单项CSV与成绩单导出增加同名文件覆盖确认，统计报表、全量导出共用同一逻辑；取消保留原文件。7个入口共21项真实窗口检查通过，原90项JUnit4全部通过，见[CSV覆盖保护改动说明](reports/CSV导出覆盖保护改动说明-2026-10-21.md)。
- 用蓝色学生档案卡替换Java默认窗口图标，提供16至256像素共8种尺寸；有主窗口所有者的弹窗继承图标。
- 修复课程类别筛选空选项；支持全部、必修课、选修课及组合筛选和重置。
- 修复分组重置、排序后编辑/删除行定位，以及重新进入选课页时学生选项未更新的问题。
- 删除、选课状态切换、统计报表/成绩单/全量导出放到后台，显示处理中并阻止重复操作，失败恢复控件。
- 出生日期、入学年份、奖惩日期和学年增加服务层校验；允许留空，错误时定位表单字段。
- 新增18项JUnit4，合计90项通过；新增实际窗口的编辑、取消、确认删除和导出回归。

## 本轮整合内容

| 第一部分内容 | 第二部分扩展 |
|---|---|
| 学生完整档案，包括民族、政治面貌、出生日期、学籍状态 | 12字段完整映射到Derby；旧8字段编辑接口也不会清空新增字段 |
| 学生、课程、成绩、选课、奖惩、班级六模块 | 所有模块均有JDBC DAO和实际持久化；班级GUI补齐新增、编辑、删除资料 |
| 按学院→专业→班级筛选 | 保留级联选择，修复父级变化后遗留无效选项的问题 |
| 五分制GPA、算术均分、已修/未修统计 | 保留原口径，保护已关联课程的学分/类别/学期 |
| CSV文件读写与CUI | 保留；CSV转义、原子替换及失败恢复沿用之前完善内容 |
| 原Swing基础界面 | 统一浅色FlatLaf和深色侧栏；八个页面、换行工具栏、空态、宽表横向滚动 |
| 原成绩修改 | 新增必填更正原因、原分/新分/原因/时间审计，并与成绩变更在同一事务内保存 |
| 原文件数据 | 一次性完整迁移；自动升级已有数据库v1/v2至v3；不覆盖未知结构 |
| 报表与导出 | 数据从业务服务读取Derby；六张业务表导出，保留扩展字段，逗号CSV带UTF-8 BOM和转义 |

## 验证证据

- 当前 JUnit **4.13.2，114项通过**，覆盖数据库、关键业务、完整迁移、回滚、文件、导出和性别统计。本轮验证见[CSV迁移校验一致性修正](reports/CSV迁移校验一致性修正-2026-10-22.md)；此前90项阶段构建记录见[CSV覆盖保护构建日志](verification/csv-overwrite-build.log)。
- 实际Swing检查八个页面、默认/最小窗口、空库六模块新增、非法学期修正、学生编辑、带原因的成绩更正与重启。另有 [界面完整流程回归](verification/ui-regression.log)，覆盖筛选、重置、排序后编辑、取消、字段定位、确认删除和三类后台导出。见 [界面日志](verification/gui-smoke.log) 和 [截图目录](verification/ui/)。
- 独立Java进程检查初始化、迁移、重复迁移拒绝、修改、重启查询、CUI EOF与正常退出，共7项。见 [结果](verification/processes/results.json)。
- 测试使用临时数据库，不接触第一部分附件或正式库。当前检查未覆盖大数据性能、所有操作组合或各平台原生DPI。

## 阅读材料

- [本轮优化完成报告](reports/第二部分优化完成报告-2026-10-21.md)
- [CSV导出覆盖保护改动说明](reports/CSV导出覆盖保护改动说明-2026-10-21.md)
- [CSV导出中途失败保护改动说明](reports/CSV导出中途失败保护改动说明-2026-10-22.md)
- [性别统计缺失值修正](reports/性别统计缺失值修正-2026-10-22.md)
- [课程CSV学分异常读取修正](reports/课程CSV学分异常读取修正-2026-10-22.md)
- [CSV迁移校验一致性修正](reports/CSV迁移校验一致性修正-2026-10-22.md)

- [第二部分整合与改动报告](reports/第二部分整合与改动报告-2026-10-21.md)
- [架构与第一部分衔接](docs/architecture-project2.md)
- [AI人机对话与系统开发记录](docs/ai-usage-log.md)
- [五分钟演示提纲](docs/demo-outline.md)

## 源码仓库

[GitHub仓库](https://github.com/guolicheng328/student-information-management-system)。

工程包含完整源码、样例CSV、构建配置、架构说明和测试证据。数据库运行目录、依赖缓存、构建产物和临时导出不纳入版本控制；从源码运行的方法见前文。
