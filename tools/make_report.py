"""Generate an objective integration report from the current verification artifacts."""
from pathlib import Path
import html
import json
import shutil
import subprocess
import xml.etree.ElementTree as ET
import fitz

root=Path(__file__).resolve().parents[1]
reports=root/"reports"
reports.mkdir(exist_ok=True)
suites=[ET.parse(p).getroot() for p in sorted((root/"target/surefire-reports").glob("TEST-*.xml"))]
total=sum(int(s.get("tests")) for s in suites)
assert total==72 and all(int(s.get(k))==0 for s in suites for k in ["failures","errors","skipped"])
assert "BUILD SUCCESS" in (root/"verification/maven-final-build.log").read_text(encoding="utf-8",errors="replace")
assert "PASS empty-store GUI six-module creation, validation recovery, edits, correction audit and Derby restart" in (root/"verification/gui-smoke.log").read_text(encoding="utf-8",errors="replace")
process=json.loads((root/"verification/processes/results.json").read_text(encoding="utf-8"))
assert len(process["checks"])==7
history=subprocess.check_output(["git","log","--reverse","--format=%h %an: %s"],cwd=root,encoding="utf-8").strip()
history="\n".join(history.splitlines()[:3])
proof=root/"verification/junit"
proof.mkdir(exist_ok=True)
for f in (root/"target/surefire-reports").glob("com.sims.*.txt"):shutil.copy2(f,proof/f.name)
rows=[(s.get("name").split(".")[-1],s.get("tests")) for s in suites]
test_md="\n".join(f"| {name} | {count} | 通过 |" for name,count in rows)

text=f'''# 第二部分整合与改动报告

日期：2026-10-21。对象：student-information-management-system-project-2。

本报告由AI辅助整理，记录实际代码改动、验证和未完成材料，不是学生独立反思或已经完成的课程最终报告。第一部分原始附件保持不变。

## 1 本轮结果

以本次用户提供的第一部分代码为基线，完整保留学生、课程、成绩、选课、奖惩、班级六模块和扩展学生字段，接入此前确认的侧栏界面、Apache Derby Embedded/JDBC、事务保护与成绩更正审计。GUI共有八个页面，包括仪表盘与报表。默认GUI数据真实保存到本项目data/derby-project2，不回写第一部分。

标准Maven clean package成功，72项JUnit4通过，失败0、错误0、跳过0。实际Swing与独立Java进程检查另计，不混入JUnit数量。

## 2 与第一部分相比改了什么

| 范围 | 第一部分 | 本轮第二部分 |
|---|---|---|
| 数据层 | File DAO与CSV | 六模块完整JDBC实现，Derby自动建表与版本升级 |
| 学生档案 | 12个实际字段 | 全部保存到Derby；旧8字段编辑接口保留新增字段 |
| 奖惩和班级 | 文件数据与业务服务 | 新增SQL表、DAO及数据库约束；班级GUI补齐维护入口 |
| 原文件数据 | CSV样例 | 明确迁移、完整校验和事务；不覆盖已有库 |
| 界面 | 既有Swing基础页面 | 深色侧栏、浅色FlatLaf、统一表格与表单，保留八页功能 |
| 响应与反馈 | 主要同步操作 | 主要读取/表单保存后台执行，拒绝旧查询结果与重复保存 |
| 成绩与删除 | 修改、级联删除 | 成绩更正原因与历史，级联涵盖奖惩，审计失败整体回滚 |
| 学期与历史 | 原有课程字段 | 空库可输入新学期；已关联课程的学分/类别/学期受保护 |
| 导出 | 原报表接口 | 六张业务表、完整学生字段、逗号CSV、UTF-8 BOM与转义 |
| 工程交付 | 第一部分源码 | 可执行依赖合并JAR、启动脚本、JUnit4、真实本地Git与技术文档 |

## 3 第一部分数据衔接

实际迁移并重开数据库核对：学生90、课程10、选课900、成绩854、班级9、奖惩7。民族、政治面貌、出生日期、学籍状态均有字段映射。保留原五分制GPA、算术平均分、按学分加权GPA和手动已修统计，未虚构学校官方制度或改变项目主题。

schema-v1创建基础表，v2新增成绩更正历史，v3新增四个学生列、班级表和奖惩表；新库顺序初始化，已有v1/v2升级至v3。未知结构或高版本拒绝覆盖。已用旧v1数据库验证升级保留学生；v2→v3使用同一增量脚本，未单独声称另有v2旧库专测。

迁移只接受全空目标。错误表头、字段数、重复主键或外键失配导致失败，不跳过坏行继续导入。第一部分原件的接收SHA256见docs/project-1-source-sha256.json。

## 4 架构和关键规则

UI调用Service，Service调用DAO接口；DaoFactory选择File/JDBC，DerbyDatabase管理连接、版本与事务。使用DAO/工厂、GPA策略、JDBC与文件模板方法，均有实际用途。完整架构与核心类图见docs/architecture-project2.md。

学生删除会在一个事务内删除成绩、选课、奖惩、档案并追加原因日志；任何一步失败全部回滚。成绩更正同样与审计一同提交，保留原分、新分、原因和真实时间。审计没有伪造操作人，删除原档案后仍保留历史编号。

已关联课程的学分、类别和学期禁止修改，避免悄悄改写历史统计。已修状态与及格获得学分分别计算。GUI新录入遇到已有成绩会要求走更正入口；兼容CUI接口使用固定审计说明。未增加老师没有要求的登录和角色权限。

## 5 实际验证

| 测试类 | 项数 | 结果 |
|---|---:|---|
{test_md}
| 总计 | 72 | 全部通过 |

Swing检查：八页、默认与最小窗口、空库六模块新增、完整学生字段、非法学期错误反馈后继续保存、学生编辑、带原因的成绩更正与重启读取。发现小窗口工具栏与仪表盘截断后已修正并重拍截图。截图来自实际Swing组件，没有使用概念效果图代替运行证据。

独立进程检查7项：初始化、完整迁移、重复导入拒绝、修改、重启读取、CUI输入结束、CUI正常退出。证据见verification/processes/results.json。完整构建见verification/maven-final-build.log，JUnit摘要见verification/junit，GUI见verification/gui-smoke.log。

边界：未遍历所有GUI操作组合；尚未验证大数据性能和各平台原生DPI。部分下拉加载、图表弹窗及确认后的删除仍为短同步操作。CSV事务只提供当前进程普通异常下的文件恢复，不将其描述为数据库级崩溃恢复。沙箱临时目录的权限问题通过正常用户权限重跑检查确认，未修改数据库规则掩盖错误。

## 6 如何运行

安装JDK21或更新版本后，双击“预览第二部分.cmd”。它使用已打包JAR，首次自动迁移本交付sample-csv中的第一部分数据，后续直接打开已有库。不需要Maven运行时、手工加JAR、数据库服务或手动建表。普通空库入口为start-gui.cmd。

重新构建：mvn clean package。单独测试：mvn test。命令启动：java -jar target/student-information-system.jar preview。导出在本项目exports目录，数据库在data/derby-project2。不要同时打开两个程序访问同一Embedded库。

## 7 Git和剩余提交材料

已建立独立.git并按真实阶段提交；下列接收基线、数据库、UI提交均由AI工具执行，如实保留AI作者，不能当作学生个人贡献证明：

```
{history}
```

GitHub尚未推送，未解决之前私有仓库的连接权限。仍需双方的实际参与与真实贡献报告、学生自行完成的无AI生成分析/反思/声明、最终课程报告、GitHub同步及不超过5分钟的演示视频。正式ZIP命名使用真实小组号和学号；本通用交接包不冒充最终提交。

## 8 当前实际界面

![学生管理](../verification/ui/students.png)

![仪表盘](../verification/ui/dashboard.png)
'''
(reports/"第二部分整合与改动报告-2026-10-21.md").write_text(text,encoding="utf-8")

def table(headers,body,widths):
    return '<table>'+''.join('<tr>'+''.join((f'<th style="width:{widths[i]}pt">' if n==0 else f'<td style="width:{widths[i]}pt">')+html.escape(str(c))+('</th>' if n==0 else '</td>') for i,c in enumerate(row))+'</tr>' for n,row in enumerate([headers]+body))+'</table>'
sections=[
    '<h1>第二部分整合与改动报告</h1><p class="meta">2026-10-21 · 技术改动与验证记录 · AI辅助整理</p><p>以用户本次提供的第一部分代码为基础，保留六个业务模块和完整学生档案，接入此前确认的侧栏界面与 Derby Embedded。第一部分原始附件未改动。</p><p><b>结果：标准 clean package 成功，72项JUnit4通过；实际GUI与7项独立进程检查通过。</b></p><h2>第一部分到第二部分</h2>'+table(['范围','本轮扩展'],[
        ('数据层','从文件DAO扩展到六模块JDBC实现，自动建表、事务与版本3升级。'),
        ('学生档案','12字段完整持久化，旧8字段接口编辑不会清空扩展字段。'),
        ('奖惩和班级','新增SQL表与约束；GUI提供新增、修改和删除班级资料。'),
        ('界面','保留八页业务，深色侧栏、浅色控件、宽表滚动和换行工具栏。'),
        ('响应与反馈','主要读取和表单保存使用后台任务，错误后保留输入。'),
        ('成绩与删除','带原因的更正审计、历史保护、关联删除和失败回滚。'),
        ('报表导出','六张业务表、完整字段、逗号CSV、BOM、引号与多行转义。')],[75,365])+ '<h2>数据完整迁移</h2><p>实际导入并重开核对：90名学生、10门课程、900条选课、854条成绩、9个班级、7条奖惩。保留民族、政治面貌、出生日期和学籍状态，以及原五分制GPA和学分规则。</p><p>本报告记录客观技术工作，不是学生独立反思或已填写完毕的最终课程报告。</p>',
    '<h1>数据与架构</h1><h2>分层和设计模式</h2><p>Swing/CUI → Service → DAO接口 → JDBC或文件。DaoFactory负责实现选择，DerbyDatabase统一连接与事务。DAO/工厂、GpaPolicy策略和AbstractJdbcDao模板方法均有实际用途，核心类图与说明见docs/architecture-project2.md。</p><h2>自动初始化与升级</h2>'+table(['版本','实际内容'],[('v1','学生、课程、成绩、选课、删除日志和版本表。'),('v2','增加成绩更正日志。'),('v3','增加四个学生字段、班级表和奖惩表。')],[50,390])+ '<p>全新数据库顺序执行脚本；旧v1/v2增量升级至v3，未知结构不覆盖。已用旧v1验证学生保留，未声称另有v2旧库专测。迁移仅接受全空目标，坏行、重复键和关联错误导致整体失败。</p><h2>事务和历史</h2><p>学生删除包含成绩、选课、奖惩、学生档案及原因审计；任何一步失败全部回滚。更正成绩与原分、新分、原因、时间记录也在同一事务提交。日志不伪造操作人，原档案删除后仍保留。</p><p>已关联课程不能改变学分、类别或学期，以免隐式改写历史GPA与学分；名称、教师等元数据仍可更正。手动已修与及格获得学分分别计算。</p><h2>连续开发证据</h2><p>独立Git仓库先保存收到的第一部分基线，再提交数据库与界面改造；基线文件摘要见docs/project-1-source-sha256.json。AI执行的提交如实使用AI作者，不编造学生历史或贡献。</p>',
    '<h1>验证与运行</h1>'+table(['JUnit4测试类','项数'],rows+[('总计','72')],[350,90])+'<h2>界面与独立进程</h2><p>实际Swing检查八页、默认/最小窗口、空库六模块新增、非法学期恢复、学生编辑、成绩更正审计和重启。独立Java进程检查7项：初始化、迁移、重复导入拒绝、修改、重启读回、EOF退出与正常退出。</p><p>证据：verification/maven-final-build.log、verification/junit、verification/gui-smoke.log、verification/processes/results.json及verification/ui截图。</p><h2>快速运行</h2><p>JDK21+环境双击“预览第二部分.cmd”，首次自动导入第一部分样例，以后打开已有库。不需要手动JAR、数据库服务或建表。普通空库入口start-gui.cmd；重新构建mvn clean package，测试mvn test。</p><p>数据库：data/derby-project2。导出：exports。不要同时以两个进程打开同一Embedded库。部分下拉、图表和确认后删除仍是短同步操作；未覆盖所有操作组合、大数据性能或跨平台原生DPI。</p><h2>仍需学生完成</h2><p>GitHub同步、真实贡献报告、独立分析/反思与声明、最终课程报告及5分钟以内视频。已提供评分对照、AI日志和演示提纲。当前通用交接包不冒充正式命名提交。</p>',
    '<h1>实际运行界面</h1><p>以下为本次实际Swing程序截图，使用第一部分样例迁移后的Derby数据。</p><h2>学生管理</h2><img src="verification/ui/students.png" width="675"><h2>仪表盘</h2><img src="verification/ui/dashboard.png" width="675">'
]
css='''body{font-family:sans-serif;font-size:10.5pt;line-height:1.5;color:#24324a;margin:0}
h1{font-size:23pt;color:#17273f;margin:0 0 15pt}h2{font-size:13pt;color:#214fa9;margin:14pt 0 6pt}
p{margin:5pt 0 9pt}.meta{font-size:10pt;color:#778398}table{border-collapse:collapse;font-size:9.5pt;margin:10pt 0}
td,th{border:0.5pt solid #dce3ed;padding:6pt;vertical-align:top}th{color:#214fa9}img{margin:3pt 0 10pt}'''
body=root/"target/report-body.pdf"
writer=fitz.DocumentWriter(str(body))
for section in sections:
    story=fitz.Story(html='<html><body>'+section+'</body></html>',user_css=css,archive=fitz.Archive(str(root)))
    more=True
    while more:
        device=writer.begin_page(fitz.paper_rect('a4'));more,_=story.place(fitz.Rect(42,40,553,798));story.draw(device);writer.end_page()
writer.close()
doc=fitz.open(body)
for i,page in enumerate(doc,1):
    page.draw_line((42,810),(553,810),color=(.85,.88,.93),width=.5)
    page.insert_text((42,825),f'PROJECT 2 | INTEGRATION REPORT | 2026-10-21                        {i} / {len(doc)}',fontsize=8,color=(.45,.5,.58))
doc.set_metadata({'title':'第二部分整合与改动报告','author':'Codex AI-assisted factual technical report'})
pdf=reports/'第二部分整合与改动报告-2026-10-21.pdf'
doc.save(pdf)
qa=root/'target/report-qa';qa.mkdir(exist_ok=True)
for i,page in enumerate(doc,1):page.get_pixmap(matrix=fitz.Matrix(1,1)).save(qa/f'page-{i}.png')
assert len(doc)==4, f'Unexpected pagination: {len(doc)}'
doc.close()
print('REPORT SUCCESS: Markdown and 4-page PDF; source verification retained')
