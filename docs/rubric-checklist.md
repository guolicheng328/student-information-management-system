# Assignment 2 评分项对照

依据用户提供的 `references/Projects1and2.pdf` 第7至13页，核对日期2026-10-21。以下是工程证据，不是预测分数。各权重是 A2 内部权重，A2 占课程总评60%。

| 评分项 | 权重 | 实现与证据 | 状态及边界 |
|---|---:|---|---|
| 2.1 GUI | 20% | Swing + FlatLaf；八个侧栏页面；六个业务模块；验证实际表单保存、编辑、错误恢复和重启，截图在 verification/ui | 已实现并验证部分实际流程；仍需学生人工体验与演示 |
| 2.2 数据库 | 20% | Derby Embedded 10.17.1.0、JDBC、DAO、schema v1→v3、外键/主键/检查约束和事务 | 已验证数据库 CRUD、失败回滚、全量CSV迁移和旧v1升级；不要求数据库服务或手动建表 |
| 2.3.1 功能与可用性 | 15% | 第一部分完整六模块及其字段；后台读写、明确校验、导出、事务删除、成绩更正审计 | 功能验证见72项JUnit4和GUI/进程证据；没有登录或角色权限，不列为老师硬性条件 |
| 2.3.2 架构 | 10% | UI/Service/DAO 分层；工厂、DAO、策略、模板方法，见architecture-project2.md | 已实现；需学生能解释实际选择，不虚构独立设计反思 |
| 2.3.3 Git | 5% | 独立 .git；真实接收基线、数据层、UI和文档阶段提交 | 本地记录已建立；GitHub推送和两位成员实际贡献记录仍需完成。导入基线与AI提交不算学生个人贡献证明 |
| 2.3.4 测试 | 10% | JUnit 4.13.2，72项；覆盖数据库、业务、CSV、架构升级与回滚 | 实际结果见verification/maven-final-build.log及测试摘要；GUI/独立进程检查另计，不混入JUnit数量 |
| 2.4 AI使用日志及视频 | 20% | 客观AI日志、技术改动报告、演示提纲 | 技术材料已整理；学生独立分析、声明、真实贡献报告与≤5分钟视频尚未完成 |

## 优秀档目标

至少两种有实际用途的模式，以及超过三种不同读操作和超过三种不同写操作，是优秀档目标，不把它们写成全部提交的最低条件。

| 读操作示例 | 对应访问 |
|---|---|
| 学号查档案及关键字查询 | JdbcStudentDao.findById/search |
| 学期与类别筛课程 | JdbcCourseDao.filter |
| 学生学期成绩 | JdbcGradeDao.byStudent |
| 学生选课 | JdbcEnrollmentDao.byStudent |
| 奖惩详情 | JdbcRewardPunishmentDao.findById |
| 班级联系方式 | JdbcClassInfoDao.findByClassName |

| 写操作示例 | 对应行为 |
|---|---|
| 新增学生及编辑完整档案 | INSERT/UPDATE students |
| 新增课程及编辑元数据 | INSERT/UPDATE courses |
| 选课登记、完成状态、取消 | INSERT/UPDATE/DELETE enrollments |
| 录入、更正成绩与审计 | INSERT/UPDATE grades、INSERT grade_changes |
| 奖惩新增、编辑、删除 | INSERT/UPDATE/DELETE reward_punishments |
| 班级资料新增、编辑、删除 | INSERT/UPDATE/DELETE classes |
| 删除学生并记录原因 | 事务级联与INSERT delete_log |

## 正式提交前仍需完成

1. 两名学生阅读代码、实际参与设计和实现，并据真实工作填写贡献，合计100%；不将AI执行的提交冒认为学生亲自提交。
2. 将开发仓库同步到双方可访问的GitHub，保留真正开发历史。现有远程私有仓库访问问题未在本轮解决，也未执行推送。
3. 学生自行完成老师指定的无AI生成文字的分析、反思与声明。本交付不代写这些部分。
4. 按 Canvas 的 A2 报告要求整理最终报告，加入真实个人信息、GitHub链接及最终图；本技术报告不能直接冒充最终课程报告。
5. 录制5分钟以内视频，覆盖 AI 使用、功能、数据库持久化和整体结构。日期与分组信息以Canvas为准。
6. 按规定命名单个提交ZIP，并保留 .git；本轮通用交接包的名字不是正式提交文件名。
