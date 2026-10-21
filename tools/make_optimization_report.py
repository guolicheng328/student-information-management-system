"""Create the current optimization report, leaving the earlier 72-test integration report as history."""
from pathlib import Path
import html
import json
import shutil
import xml.etree.ElementTree as ET
import fitz

root=Path(__file__).resolve().parents[1]
reports=root/'reports';reports.mkdir(exist_ok=True)
suites=[ET.parse(path).getroot() for path in sorted((root/'target/surefire-reports').glob('TEST-*.xml'))]
assert sum(int(s.get('tests')) for s in suites)==90
assert all(int(s.get(k))==0 for s in suites for k in ['failures','errors','skipped'])
assert 'BUILD SUCCESS' in (root/'verification/optimization-build.log').read_text(encoding='utf-8',errors='replace')
assert 'UI_REGRESSION_SUCCESS' in (root/'verification/ui-regression.log').read_text(encoding='utf-8',errors='replace')
assert 'PASS empty-store GUI six-module creation' in (root/'verification/gui-smoke.log').read_text(encoding='utf-8',errors='replace')
assert len(json.loads((root/'verification/processes/results.json').read_text(encoding='utf-8'))['checks'])==7
proof=root/'verification/junit';proof.mkdir(exist_ok=True)
for file in (root/'target/surefire-reports').glob('com.sims.*.txt'):shutil.copy2(file,proof/file.name)
rows=[(s.get('name').split('.')[-1],s.get('tests')) for s in suites]
test_table='\n'.join(f'| {name} | {count} | 通过 |' for name,count in rows)
changes=[
    ('课程筛选','补齐全部、必修课、选修课，增加重置，验证组合条件和快速切换。'),
    ('分组筛选','重置真正清空学院/专业/班级；父级切换只触发一次完整查询。'),
    ('行定位','学生编辑预填统一模型索引，奖惩和选课的行操作支持排序后的正确记录。'),
    ('导航刷新','重新进入选课页时重新读取学生选项；奖惩页刷新院系选项。'),
    ('删除与状态','学生、课程、成绩、奖惩、班级删除，以及选课状态/取消改为后台执行。'),
    ('报表导出','统计报表、成绩单、全量和单表导出后台执行，界面参数先取快照。'),
    ('忙碌与失败','显示处理中、冻结当前视图控件、拒绝重复派发，失败恢复原控件状态。'),
    ('输入校验','新建/编辑时校验出生日期、入学年份、奖惩日期和学年，允许留空。'),
    ('字段反馈','给出格式提示，错误时保留输入、聚焦并标红对应字段。'),
]
change_md='\n'.join(f'| {name} | {description} |' for name,description in changes)
md=f'''# 第二部分优化完成报告

日期：2026-10-21。工程：student-information-management-system-project-2。

按用户“一项一项来”的要求完成本轮优化，继续保留第一部分原件、同一主题、六模块和既有Derby数据库。用户明确本阶段只形成独立Project 2文件夹，身份信息、小组号、正式材料与远程同步留到之后。

## 1 逐项结果

| 项目 | 实际改动 |
|---|---|
{change_md}

本轮没有替换数据库或JUnit版本；继续Java21+、Maven、Swing、Apache Derby Embedded/JDBC和JUnit4。已有事务、审计和历史保护继续生效。

## 2 输入规则

- 出生日期可留空；填写时为有效YYYY-MM-DD，不能晚于今天。
- 入学年份可留空；填写时为非零开头四位数字，例如2024。不新增未经确认的招生年份范围。
- 奖惩日期可留空；填写时为真实日历日期；学年填写时为连续两年，例如2024-2025。
- 不强制联系方式必须为大陆11位手机号，保留第一部分原有短号码/其他联系方式。
- 规则位于服务层，CSV和Derby均执行；FieldValidationException只携带字段名，不依赖Swing。数据迁移继续保留第一部分原始内容，不擅自改写历史数据。

## 3 实际验证

90项JUnit4通过，失败0、错误0、跳过0。新增加的18项为：课程Swing筛选3项、异步任务3项、资料校验在CSV/Derby各6项，共12项。原72项保持通过。

| 测试类 | 项数 | 结果 |
|---|---:|---|
{test_table}
| 总计 | 90 | 全部通过 |

实际窗口回归通过以下流程：

1. 学生院系筛选、重置、姓名排序、编辑预填、取消不保存、日期/年份错误定位后修正保存。
2. 课程类别查询、重置、已关联课程的老师信息编辑。
3. 奖惩倒序后的正确编辑、删除取消与确认删除。
4. 班级编辑、取消删除、只删除班级联系资料并保留学生。
5. 已修状态更新、取消选课的取消与确认。
6. 六张业务表、统计报表、成绩单后台导出。
7. 成绩、课程、学生删除的取消与确认，以及学生级联删除和审计；重启后保留修改与删除。

另已重跑八页展示、默认/最小窗口、空库新增和更正流程，以及7项独立进程检查。GUI流程是独立运行证据，不混入JUnit项数。验证范围未覆盖所有操作组合、跨平台原生DPI或大数据性能上限。

证据：verification/optimization-build.log、verification/junit、verification/ui-regression.log、verification/gui-smoke.log、verification/processes/results.json。

## 4 现在如何使用

直接打开本工程文件夹，双击“预览第二部分.cmd”。需要JDK21+；已包含target/student-information-system.jar，运行时不需要Maven、手动JAR或数据库服务。首次自动导入第一部分样例，之后读取已有data/derby-project2，保持用户更改。

普通空库入口为start-gui.cmd，CUI入口为start-cui.cmd，源码在src，样例在sample-csv，设计和评分对照在docs，测试证据在verification。正式报告、身份与GitHub由用户安排到后续阶段；本报告是客观技术记录。

旧“第二部分整合与改动报告”记录整合阶段72项测试；本报告和README为当前90项优化状态。此前ZIP保留为上阶段快照，本Project 2文件夹为当前最新工程。

## 5 实际截图

![课程筛选与重置](../verification/ui/courses.png)

![日期校验与字段定位](../verification/ui-regression/date-validation.png)
'''
(reports/'第二部分优化完成报告-2026-10-21.md').write_text(md,encoding='utf-8')

def table(headers,values,widths):
    return '<table>'+''.join('<tr>'+''.join((f'<th style="width:{widths[i]}pt">' if n==0 else f'<td style="width:{widths[i]}pt">')+html.escape(str(c))+('</th>' if n==0 else '</td>') for i,c in enumerate(row))+'</tr>' for n,row in enumerate([headers]+values))+'</table>'
sections=[
    '<h1>第二部分优化完成报告</h1><p class="meta">2026-10-21 · Project 2 · 客观技术记录</p><p>按用户要求逐项修复筛选、补查操作流程、改善后台操作与校验，继续在独立Project 2文件夹交付。第一部分原件保持不变。</p><p><b>结果：90项JUnit4全部通过，真实窗口回归和7项独立进程检查通过。</b></p>'+table(['项目','实际改动'],changes,[72,368])+'<h2>输入规则</h2><p>出生日期、入学年份、奖惩日期和学年允许留空；填写时校验真实日期、四位年份或连续学年。出生日期不得晚于今天。不增加未经确认的招生范围，不强制大陆11位手机号。服务层规则同时作用于CSV和Derby。</p>',
    '<h1>验证与使用</h1>'+table(['JUnit4测试类','项数'],rows+[('总计','90')],[350,90])+'<p>新增18项：实际Swing课程筛选3项、异步任务3项、两种存储的资料校验12项。原72项保持通过。</p><h2>真实窗口回归</h2><p>已验证筛选与重置、排序后编辑、取消不保存、日期错误定位后修正、奖惩与班级维护、选课状态和确认取消、三类后台报表导出、成绩/课程/学生确认删除及重启。八页显示、最小窗口与空库流程也已重跑。</p><p>证据：verification/optimization-build.log、verification/junit、verification/ui-regression.log、verification/gui-smoke.log与verification/processes/results.json。未声称覆盖所有组合、原生DPI或大数据性能。</p><h2>打开工程</h2><p>JDK21+环境中双击“预览第二部分.cmd”。已带可运行JAR，自动初始化Derby，无需手动数据库服务或手动添加JAR。源码在src，说明在docs，验证在verification。</p><p>按用户最新安排，身份、小组号、正式报告、贡献与远程同步留到之后。当前文件夹为最新工程，旧ZIP与72项报告保留为历史快照。</p>',
    '<h1>实际运行截图</h1><h2>课程类别和重置</h2><img src="verification/ui/courses.png" width="675"><h2>输入错误定位</h2><p>保留用户输入，定位出生日期并显示具体错误；修正后可以继续保存。</p><img src="verification/ui-regression/date-validation.png" width="310">'
]
css='''body{font-family:sans-serif;font-size:10.5pt;line-height:1.45;color:#24324a;margin:0}h1{font-size:23pt;color:#17273f;margin:0 0 15pt}h2{font-size:13pt;color:#214fa9;margin:13pt 0 6pt}p{margin:5pt 0 9pt}.meta{font-size:10pt;color:#778398}table{border-collapse:collapse;font-size:9pt;margin:8pt 0}td,th{border:0.5pt solid #dce3ed;padding:5pt;vertical-align:top}th{color:#214fa9}img{margin:3pt 0 6pt}'''
temporary=root/'target/optimization-report-body.pdf';writer=fitz.DocumentWriter(str(temporary))
for section in sections:
    story=fitz.Story(html='<html><body>'+section+'</body></html>',user_css=css,archive=fitz.Archive(str(root)))
    more=True
    while more:
        device=writer.begin_page(fitz.paper_rect('a4'));more,_=story.place(fitz.Rect(42,40,553,798));story.draw(device);writer.end_page()
writer.close();document=fitz.open(temporary)
for n,page in enumerate(document,1):
    page.draw_line((42,810),(553,810),color=(.85,.88,.93),width=.5)
    page.insert_text((42,825),f'PROJECT 2 | OPTIMIZATION REPORT | 2026-10-21                       {n} / {len(document)}',fontsize=8,color=(.45,.5,.58))
document.set_metadata({'title':'第二部分优化完成报告','author':'Codex AI-assisted factual technical report'})
document.save(reports/'第二部分优化完成报告-2026-10-21.pdf')
qa=root/'target/optimization-report-qa';qa.mkdir(exist_ok=True)
for n,page in enumerate(document,1):page.get_pixmap(matrix=fitz.Matrix(1,1)).save(qa/f'page-{n}.png')
assert len(document)==3,f'Unexpected pagination: {len(document)}'
document.close();print('OPTIMIZATION REPORT SUCCESS: 90 tests verified; Markdown and 3-page PDF')
