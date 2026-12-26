# Pakki Tareekh: plan

HLT-WM-10, Crop Residue Collection Scheduling. Built solo by Ojas.

Final submission is due before **27 Dec 2026, 10:00 PM IST**. Commits after that do not count. This is the only date in this plan.

Exact numbers, rules, API and screen text are in [spec.md](spec.md).

## What it is

Farmers burn straw because nobody can tell them when a machine will come. Pakki Tareekh gives each farmer one date by which the field will be empty, and keeps that date when a machine breaks.

A field is empty only when a baler has packed the straw **and** a truck has taken it away. If the system can't give a date, it says so early.

Pitch line: "Other tools book a machine. We give a date, and we keep it when a machine breaks."

## The one journey that must work

1. Open the site and click **Open a mock season**.
2. See the board: a map of 44 straw lots, the balers, trucks and buyers.
3. Click **Make the plan**. Three plans appear: first-call-first, urgent-first, and ours.
4. Click **Race the plans**. Two maps play the season side by side.
5. Click **Give the dates**. Each farmer gets a date or an early no.
6. Scan a QR code and see that farmer's page on a phone.
7. Pick a baler and click **Stop this baler**.
8. The plan is repaired. The board shows "{n} of {m} dates hold", and the farmer page updates.

## Decisions

| Question | Decision | Why |
| --- | --- | --- |
| Separate backend? | Yes, Spring Boot | The scheduler is Java with a native solver (OR-Tools), so it needs a server |
| Separate frontend hosting? | No | The React build is copied into the Spring Boot app. One Docker image, one URL, no CORS, no proxy |
| Host | Railway trial, one service | 1 GB memory, no card, does not sleep |
| Backup host | Render free, same Docker image | Works, but has about a tenth of a CPU. Set `SOLVER_SECONDS=40` there |
| Database | None. Seasons live in memory behind a `SeasonStore` interface | All data is mock and each visitor gets a new season. A restart clears old seasons |
| Long solves | Plain HTTP request, one solve at a time | A solve takes seconds. No job queue and no polling for progress |
| Default season | Few machines: 2 balers, 4 trucks | With plenty of machines every plan collects everything, so there is nothing to compare |
| Login, SMS, payments, map tiles | None | Mock data only |

**Stack.** API: Java 21, Spring Boot 4.1.3, Maven, OR-Tools 9.14.6206, JUnit. Web: React, Vite, TypeScript, Tailwind, React Router, TanStack Query, `motion`, `lucide-react`, `qrcode.react`, Vitest. For web packages, install the current stable version and commit the lockfile.

**Do not add:** PostgreSQL, Flyway, Vercel, shadcn, Zustand, Lottie, generative icons, a job queue, or Playwright.

**Folders:** `api/`, `web/`, `docs/`, and one `Dockerfile` in the root.

## Build order

Finish one step before starting the next. A step is done when its check passes on `main`.

| # | Step | Done when |
| --- | --- | --- |
| 1 | Skeleton: Spring Boot, React, Dockerfile, `/api/health` that solves a tiny model | `docker run` shows the start page, and health says `OPTIMAL` |
| 2 | Deploy the skeleton to Railway | The public URL shows the same thing |
| 3 | Season generator, distances, create and read a season | The same seed gives the same season twice |
| 4 | Plan checker and the two manual planners | One broken plan per limit is rejected. A 3-lot season matches a hand calculation |
| 5 | Our solver plan and the plan endpoint | For seeds 1 to 10 at both levels, the checker passes and ours never leaves more straw than the manual plans |
| 6 | Board: map, lot list, day strip, plan switch, results | Journey steps 1 to 3 work in the browser |
| 7 | Race screen | Both maps share one clock and stop together |
| 8 | Give the dates, farmer page, QR code | A real phone opens the page from the QR code on the live URL |
| 9 | Stop a baler and repair | Journey steps 7 and 8 work on the live URL |
| 10 | Polish: loading, errors, phone width, keyboard, reduced motion | The full journey works at 360 px wide and with the keyboard only |
| 11 | README, demo video, submission | A new person can run the project from the README |

**Only after step 11:** add and remove a lot, then a results page for 30 seasons, then the Punjabi farmer page (only if someone who reads Punjabi checks it).

**If time runs short, cut in this order:** race animation (show the two final maps instead), then early-no causes.

**Never cut:** the live URL, the two manual plans, the farmer date, and the repair.

## Submission checklist

- `HyperLearningTech` is invited to the private repo, and all commits are pushed.
- The initial PPT is submitted. If it names a different stack, the README explains the change.
- The live URL opens on a phone using mobile data.
- A short demo video is recorded, in case the live site fails.
- No secrets are in the repo history.
- The README has: problem ID and track, live URL and screenshot, problem, solution and users, features, setup, tests, architecture, results marked "mock data", known limits, and where AI was used.
- There are no deploys while judging is going on, because a restart clears open seasons.

## Known limits to state honestly

- All data is mock. Distances are estimates, not road routes.
- Balers are planned in whole days, not hours.
- The coordinator must enter how long a baler will be stopped.
- With enough machines, the urgent-first method can collect as much straw as our plan. Ours then only saves truck travel.
- We do not claim that this stops burning or saves a specific amount of carbon.
