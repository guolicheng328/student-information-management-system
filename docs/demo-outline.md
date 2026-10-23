# Five-minute Project 2 demonstration outline

This outline follows the user workflow and covers the GUI, persistence, code structure, and actual AI-assisted development. Record with the English preview database (`preview-project2.cmd`) or a separate path such as `-Dsims.db=data/video-demo-db`. Avoid deleting records in the default database solely for the video.

| Time | Show and explain |
|---|---|
| 0:00–0:35 | Introduce the same student system in both projects: Project 1 used CUI/CSV; Project 2 adds Swing/Derby. Briefly point to the actual AI-assisted design and review record. |
| 0:35–1:15 | Open the preview; show the extended student profile and college/major/class filters. Add and edit a test student. |
| 1:15–2:00 | Add a course, enroll a student, enter a grade, and explain completion status versus earned credits. |
| 2:00–2:35 | Correct the grade with a reason; view the audit record. Show awards/actions and class details. |
| 2:35–3:10 | Close and reopen; find the same records to demonstrate persistence. Show a deletion impact prompt and deletion history if appropriate. |
| 3:10–3:40 | Show dashboard/group statistics and a CSV export, including existing-file confirmation. |
| 3:40–4:30 | Open the UI, service, and DAO packages; point out DaoFactory, GPA policy, automatic schema initialization, and transaction handling. |
| 4:30–4:55 | Show the JUnit 4 result and explain what the tests cover. Finish under five minutes. |

Before recording, verify the application opens from the same folder and run `mvn test`. Keep any test records in the isolated preview database.
