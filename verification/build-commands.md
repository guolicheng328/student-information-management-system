# 实际构建记录

日期：2026-10-21。

1. 在工作区根目录使用已有Maven缓存执行 `mvn -o -f student-information-management-system-project-2/pom.xml clean package -B`，18:31:53成功，72项JUnit4通过。
2. 最后修正选课页的摘要布局后，重新执行 `mvn -o -f student-information-management-system-project-2/pom.xml package -B`，18:39:56成功，72项JUnit4通过。最终构建日志保存的是此后一次包含测试的构建，见maven-final-build.log。
3. 使用最终JAR再次运行Project2GuiSmoke和verify_processes.py，八页及实际表单流程通过、7项独立进程检查通过。

-o仅用于本次环境复用已有缓存，不是项目运行要求。一般环境首次构建使用标准 `mvn clean package`，由Maven自动获取依赖，无需手工添加JAR。当前打包程序可直接用JDK21+运行。


## 本轮优化后的构建

2026-10-21 19:00:19，执行 `mvn -o -f student-information-management-system-project-2/pom.xml package -B` 成功，90项JUnit4通过，见optimization-build.log。随后实际窗口回归、八页/空库原流程及7项独立进程检查均成功。当前优化报告引用此日志，原72项日志为整合阶段历史记录。
