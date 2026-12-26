# Pakki Tareekh

Solo hackathon project by Ojas. `docs/plan.md` has the decisions and build order. `docs/spec.md` has the exact rules. If they disagree with anything older, they win.

## How we work

- Work on one step of `docs/plan.md` at a time, on `main`. Do not start the next step until the check of the current one passes.
- Split each step into small commits. For each one: make the change, run the build and tests, stage the files, then stop.
- When you stop, give a 2–3 line summary, how to try it, and a commit message. Ojas commits and pushes. Never commit or push yourself.
- Commit messages look like `feat(planner): add daily truck hour limit`. Never `update` or `final code`. Types: `feat`, `fix`, `test`, `refactor`, `docs`, `style`, `chore`. Add a body when the reason is not obvious.
- After each step, explain in a few plain sentences how the new code works. Ojas must be able to explain all of it to a judge.

## Scope

- Do not add a library, service, feature or screen that is not in the plan. If you think one is needed, ask first.
- If a decision in the plan turns out to be wrong, say so and propose a change. Do not work around it silently.
- Do not add schedules, deadlines or clock times to any file.
- Prefer the simplest code that passes the step's check.
- When choices conflict, pick in this order: the live app stays working, the core journey is complete, the UI is smooth, then new features.

## UI feedback

- Every action gives feedback within 100 ms. Disable a button while its request runs.
- While a solve runs, show progress and keep the previous plan visible. Never freeze or blank the page.
- Every screen has loading, empty, error and success states. Errors say what happened and what to do next.

## Hackathon rules

- Write project files by hand. No Spring Initializr, `create vite`, starter templates or copied boilerplate.
- Do not reuse code or numbers from before the hackathon. Every result shown must come from this code.
- Mock data only. Show the "Mock data" label on every screen.
- Never put secrets in the repo.

## Commands

- API tests: `mvn -f api/pom.xml test`
- Web: `pnpm -C web dev`, `pnpm -C web test`, `pnpm -C web build`
- Full app: `docker build -t pakki . && docker run --rm -p 8080:8080 pakki`
