# Instructions for coding agents

Hackathon entry for HLT-WM-10, Crop Residue Collection Scheduling.
Build window: 26 Dec 2026 10:00 PM to 27 Dec 2026 10:00 PM IST. Submit by 9:30 PM.

## What earns points

| Area | Points |
|---|---|
| GitHub development and progress | 25 |
| Live presentation (8 of these are the demo) | 20 |
| Working MVP | 15 |
| Live deployment | 10 |
| Technical implementation | 10 |
| Problem understanding, innovation, impact, documentation | 5 each |

When choices conflict, pick in this order: the live app stays working, the core journey is complete, the UI is smooth, then new features.



## Git and commits (25 points)

The history must show the real work of every member.


**Making commits**
- One commit is one complete, working change. Suggest a commit as soon as you reach one; do not save up hours of work for a single commit.
- Before each commit: build and tests pass, then show the member the diff with a 2-3 line explanation. Commit after they approve.
- Format: `type(scope): what changed`, using `feat`, `fix`, `test`, `refactor`, `docs`, `style` or `chore`. Add a body when the reason is not obvious.
  - Good: `feat(planner): reject lots that miss their sow-by date`
  - Bad: `update`, `changes`, `final fix`
- Don't make very large changes and bulk them into a single commit divide large task into multiple separete commits
**Never**
- Pad the history: no empty commits, whitespace-only commits or one change split up to raise the count.
- Remove AI co-author lines to hide AI use.
- Squash, rebase or force-push shared history. Use normal merge commits so each member's work stays visible.
- Push code that breaks `main`. `main` is what the judges see.


## UI and UX



**Smoothness**
- Every action gives feedback within 100 ms. Disable a button while its request runs.
- Solving takes seconds: show progress and keep the previous plan visible. Never freeze or blank the page.
- Every screen has loading, empty, error and success states. Errors say what happened and what to do next.



