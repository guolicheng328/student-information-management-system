# 数据库改动的 GitHub 同步

目标仓库：`guolicheng328/student-information-management-system`。用户已要求同步本次数据库代码与 Markdown；当前准备以新分支 `feature/derby-storage` 保存，供团队审阅后合并。

用户随后选择直接交付文件包，本轮按文件包完成，不再等待远程授权。以下 GitHub 操作说明供团队后续使用，当前没有进行远程上传。

## 当前阻碍

2026-10-19 检查：当前 GitHub 连接账号为 `Shaozecheng-hash`，读取目标仓库元数据返回 404。此前本机 Git 也返回认证失败。当前未声称同步成功，未向远程写入文件。

仓库所有者需要给当前账号相应的仓库权限，并确保连接可访问该私有仓库。账号有写权限且连接能读取后，才能实际创建分支并上传；不要把修改仓库可见性当作必要步骤。

## 准备同步的内容

- 沿用原项目目录层级：更新根 pom.xml 和 src，而非把另一个完整项目随意塞入原仓库。
- 新增 Derby JDBC DAO、建表脚本、严格 CSV 迁移、事务保护与 16 项测试。
- 包含原 CUI/CSV 实现及演示 CSV，支持两次作业连续开发。
- Markdown 包括 README、docs/database.md、docs/changes.md、docs/testing.md。
- 保留原项目历史与队友的其他文件；不上传本机 data、target、依赖缓存、网页快照、旧日志或课程原始附件。
- GitHub 保存代码、建表脚本和演示数据；不会成为在线数据库，也不会自动同步两人本地实际新增的数据库记录。

## 可审阅的本地同步包

生成位置：`deliverables/github-sync/`。repository 子目录是完整可构建的项目布局；changes.patch 是相对用户提供的原始源码快照生成的增量补丁；sync-manifest.json 列出增量文件及内容哈希。

补丁仅代表提供快照的差异，远程可能已有新进展。恢复访问后必须先读取最新 main，对照原始文件再应用，发现冲突就保留双方修改并处理，不能直接覆盖队友的新提交。

手动应用方式是在已获得访问权限的真实仓库副本内：

```powershell
git switch -c feature/derby-storage
git apply --check 路径/changes.patch
git apply 路径/changes.patch
mvn clean package
git add pom.xml src README.md UPSTREAM-README.md docs sample-csv tools start-gui.cmd start-cui.cmd .gitignore
git commit -m "Add Derby storage and database integration tests"
git push -u origin feature/derby-storage
```

如果 --check 失败，先检查差异而非强行应用。不要把 ZIP 压缩包本身当作源码上传到仓库，也不 force push main。上面命令是待访问恢复后的工作方法，不是已经执行成功的记录。提交时据实记录 AI 协作，不替学生虚构作者与贡献。
