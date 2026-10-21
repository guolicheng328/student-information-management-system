# 第二部分工作规则

本目录基于用户提供的第一部分连续扩展。原始附件在上一级 student-information-management-system-project-1，未经用户要求不得改动。

- Java21+、Maven、Swing/FlatLaf、Apache Derby Embedded/JDBC、JUnit4；不得换数据库或JUnit主版本。
- 保留六模块及扩展学生字段、五分制GPA和第一部分CUI，UI/Service/DAO分层。
- 构建 mvn clean package，测试 mvn test；预览 java -jar target/student-information-system.jar preview。
- 数据库自动初始化并按版本升级；迁移不能覆盖非空库；学生级联删除和成绩审计必须事务原子化。
- 验证后更新 docs/rubric-checklist.md、docs/ai-usage-log.md 和 reports 中客观改动报告，不将未经验证的事项标为通过。
- AI提交使用真实AI作者，不虚构学生作者、时间、贡献、评审反馈或GitHub推送。
- 用户于2026-10-21明确要求后续Git提交与推送由本人操作；AI只修改、检查并提供提交说明及命令，不自动commit、push或改写历史，除非用户再次明确授权。
- 项目说明与改动报告聚焦功能、架构、运行方法和测试；删除分支、远程同步过程等仓库维护细节不写入项目说明。
- 学生独立反思、声明和真实贡献由学生本人完成；不得代写或改成学生口吻。
- 当前90项JUnit4通过；八页Swing/空库流程、筛选与重置、排序后编辑、取消、确认删除、字段定位、后台导出及7项独立进程检查有证据。当前报告为reports/第二部分优化完成报告-2026-10-21.md，旧72项报告保留为整合阶段记录。用户要求本阶段只形成Project 2文件夹，身份、正式材料和GitHub留到之后。详见README。
