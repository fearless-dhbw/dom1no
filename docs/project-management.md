# Working with YouTrack

YouTrack holds our tasks, responsibility and recorded effort; this repository holds the specification, designs and code. Use the issue to connect the two.

## Find the current work

The [current Scrum board](https://dom1no-dhbw.youtrack.cloud/agiles/204-2/current) shows **Elaboration#4**, focused on the Midterm hand-in, reports and presentation. The [dashboard](https://dom1no-dhbw.youtrack.cloud/dashboard?id=177-4) collects board and reporting views; its update is tracked in [DOM-61](https://dom1no-dhbw.youtrack.cloud/issue/DOM-61). The [repository guide](../README.md#understand-the-project) connects the specification, designs, tests and application.

| Elaboration sprint (2026) | Main focus |
| --- | --- |
| [#1 · 11–18 Nov](https://dom1no-dhbw.youtrack.cloud/agiles/204-2/218-2) | Review the specification, select a stack and establish Scrum/IDE reporting. |
| [#2 · 19–26 Nov](https://dom1no-dhbw.youtrack.cloud/agiles/204-2/218-3) | Architecture, design and preparation for implementation. |
| [#3 · 27 Nov–3 Dec](https://dom1no-dhbw.youtrack.cloud/agiles/204-2/218-4) | Implement DUC-01 and DUC-02, test them with Cucumber and demonstrate the application. |
| [#4 · 4–10 Dec](https://dom1no-dhbw.youtrack.cloud/agiles/204-2/218-5) | Midterm documents, reports, handout, UI polish and presentation rehearsal. |

Both detailed use cases now have working application code and executable tests. The **Construction backlog** holds proposed next goals: [online joining (DOM-75)](https://dom1no-dhbw.youtrack.cloud/issue/DOM-75), [private rooms (DOM-76)](https://dom1no-dhbw.youtrack.cloud/issue/DOM-76), [friend chat (DOM-77)](https://dom1no-dhbw.youtrack.cloud/issue/DOM-77), [CI automation (DOM-78)](https://dom1no-dhbw.youtrack.cloud/issue/DOM-78) and [quality measurements/refactoring (DOM-79)](https://dom1no-dhbw.youtrack.cloud/issue/DOM-79). Priorities and estimates are provisional; the team still needs to choose owners and schedule a sprint. Public views are read-only; sign in with your own team account to participate.

## Take a task through to review

1. **Coordinate before starting.** Read the issue, linked material and comments. Check with its assignee before taking over or duplicating work. When scheduling backlog work, agree on one responsible **Assignee**, a realistic **Estimation**, and the relevant sprint.
2. **Classify the work.** **Phase** identifies the lifecycle stage (Midterm Elaboration; planned Semester 2 Construction); **RUP Workflow** identifies the kind of work, such as Requirements or Analysis and Design. Use the existing `UC-DUC-01` or `UC-DUC-02` tags for use-case work. For work shared across both, retain both tags and `UC-MULTI`; record the effort once, not in full against each use case. Do not assign unrelated setup or reporting work to a game use case.
3. **Time actual work.** Set the issue to **In Progress** when you start. Move it back to **Open** when pausing, or **Fixed** when finished. Leaving In Progress stops YouTrack's timer and creates a work entry automatically. Do not leave it running during breaks or add the same interval manually.
4. **Connect the change.** Include the real issue ID in the commit message, for example `DOM-30: clarify match setup`. Once pushed to the connected repository, the commit should appear in the issue's **VCS changes**. Link the actual commit or pull request in the issue when sharing the result. [`.gitmessage`](../.gitmessage) is a reminder, not automatic linkage; enable it in a new checkout with `git config --local commit.template .gitmessage`.
5. **Share the result or blocker.** Comment on what changed, what you checked and what still needs attention, with links to the relevant material. For a review, record findings and unresolved questions so the owner can act. If blocked, stop the timer and explain what is needed to continue.

## Work from VS Code

Open the team repository in VS Code. Install **YouTrack for VS Code** (`maximtrp.youtrack-ext`), then choose **YouTrack: Add a Server**. Enter `https://dom1no-dhbw.youtrack.cloud` and your own [YouTrack token](https://www.jetbrains.com/help/youtrack/cloud/Manage-Permanent-Token.html) in the masked API-key prompt. The extension stores it in VS Code SecretStorage; do not put it in repository settings, chat or screenshots.

Select the server, **dom1no — Elaboration Scrum**, the **dom1no** project and the current sprint (Elaboration#4 for the Midterm), then your actual task. Right-click it and use **Update → Issue State → In Progress** to start work; choose Open or Fixed to stop. These state changes use the same YouTrack timer as the browser, not a separate IDE timer.

## Read effort and progress

- [Current sprint burndown](https://dom1no-dhbw.youtrack.cloud/agiles/204-2/218-5?chart) — remaining estimates and recorded time. Finishing an estimated task is not the same as spending that estimated duration.
- **Person:** [actual time by work author](https://dom1no-dhbw.youtrack.cloud/reports/time/227-1).
- **RUP workflow:** [actual time by workflow](https://dom1no-dhbw.youtrack.cloud/reports/time/227-2).
- **Use case:** [DUC-01-only](https://dom1no-dhbw.youtrack.cloud/reports/time/227-3), [DUC-02-only](https://dom1no-dhbw.youtrack.cloud/reports/time/227-4) and [shared work](https://dom1no-dhbw.youtrack.cloud/reports/time/227-5). Shared work is reported separately so it is not counted twice.
- **RUP phase:** [actual time by phase](https://dom1no-dhbw.youtrack.cloud/reports/time/227-6).
- [Cumulative report](https://dom1no-dhbw.youtrack.cloud/reports/cumulativeFlow/563-0) — spent time grouped by RUP workflow; the report and dashboard were updated under [DOM-61](https://dom1no-dhbw.youtrack.cloud/issue/DOM-61) and [DOM-57](https://dom1no-dhbw.youtrack.cloud/issue/DOM-57).

For a concrete estimate-versus-actual example, [DOM-60](https://dom1no-dhbw.youtrack.cloud/issue/DOM-60) recorded 3h 11m against a 2h 30m estimate for the redesigned gameplay UI. Use the live reports above for team totals: recorded time and estimates change as work continues and entries are corrected. The Phase and RUP Workflow fields explain *where* effort was spent; they do not prove that every hour of project work was captured.

The [Week 6 blog post](https://dom1no.nulkode.dev/2026/11/11/week-6-making-our-project-work-visible/) contains the demonstration evidence for planning, reports, IDE timing and Git integration.
