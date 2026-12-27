# Pakki Tareekh: plan

HLT-WM-10, Crop Residue Collection Scheduling. Waste Management track. Built solo by Ojas.

Final submission is due before **27 Dec 2026, 10:00 PM IST**. Commits after that do not count. This is the only deadline in this plan.

This file is complete on its own. Every decision is made. Change one only if a build step fails its check.

## What it is

Farmers burn straw because nobody can tell them when a machine will come. Pakki Tareekh gives each farmer one date by which the field will be empty, and works to keep that date when a machine breaks.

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

## What the judges score

| Area | Points | What earns them here |
| --- | --- | --- |
| GitHub progress | 25 | One issue and several small, real commits per build step |
| Live presentation | 20 | The race, the judge's phone, the broken baler |
| Working product | 15 | The journey above, with no dead end |
| Live deployment | 10 | A public URL from step 2 onwards, no login |
| Technical implementation | 10 | Solver, separate plan checker, input checks, clear errors |
| Problem, innovation, impact, documentation | 5 each | Early no, dates that hold, tonnes and km compared, README |

Award targets, in order: Waste Management, Best UI/UX, Best Innovation, Most Critical Need.

Rules that affect the build:

- Write project files by hand. No starter templates or copied projects.
- Do not use code or numbers from before kickoff. Every result shown must come from this build.
- AI tools are allowed. List their use in the README, and be able to explain all the code.
- No fake or padded commits.

## Decisions

| Question | Decision | Why |
| --- | --- | --- |
| Separate backend? | Yes, Spring Boot | The scheduler is Java with a native solver, so it needs a server |
| Separate frontend hosting? | No | The React build is copied into the Spring Boot app. One Docker image, one URL, no CORS |
| Host | Railway trial, one service | 1 GB memory, no card, does not sleep |
| Backup host | Render free, same Docker image | Slower CPU. Set `SOLVER_SECONDS=40` there |
| Database | None. Seasons live in memory behind a `SeasonStore` interface | All data is mock and each visitor gets a new season |
| Long solves | Plain HTTP request, one solve at a time | A solve takes seconds. No job queue |
| Default season | Just enough machines: 3 balers, 5 trucks | With 2 balers no planner can collect all the straw: they can pack 1,440 t in 16 days and there are 1,465 t |
| Map | Our own SVG drawing | Village names are invented, so real map tiles would mislead |
| Farmer languages | Hindi (default) and English | Punjabi only after a reader checks it |
| Repair priority | Dates first, then straw, then distance | The promise is the product |
| Login, SMS, payments | None | Mock data only |

**Stack.** API: Java 21, Spring Boot 4.1.3, Maven, OR-Tools 9.14.6206, JUnit. Web: React, Vite, TypeScript, Tailwind, React Router, TanStack Query, `motion`, `lucide-react`, `qrcode.react`, `@fontsource/mukta`, Vitest. For web packages, install the current stable version and commit the lockfile.

**Do not add:** PostgreSQL, Flyway, Vercel, shadcn, Zustand, Lottie, generative icons, a job queue, or Playwright.

**Folders:** `api/`, `web/`, `docs/`, and one `Dockerfile` in the root.

**Docker:** build `web` with Node, copy `dist` into the API's `static` folder, build the jar with Maven, run it on `eclipse-temurin:21-jre-jammy`. Do not use Alpine, because OR-Tools needs `glibc`.

**Settings:** `PORT` (default 8080), `SOLVER_SECONDS=8` (total for one solve), `JAVA_TOOL_OPTIONS=-Xmx384m` (use `-Xmx256m` on Render).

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

**Only after step 11:** add and remove a lot, then a results page for 30 seasons, then the Punjabi farmer page.

**If time runs short, cut in this order:** race animation (show the two final maps instead), then early-no causes.

**Never cut:** the live URL, the two manual plans, the farmer date, and the repair.

## Mock season

The same seed always gives the same season. The demo uses seed `10`. Do not search for a better one.

| Item | Value |
| --- | --- |
| Area | 45 × 45 km, south-west corner at 30.00 N, 75.40 E |
| Villages | 6, placed at random at least 5 km from the edge: Keharpur, Sonkhera, Neelwal, Jandgarh, Motipind, Rattanwas |
| Lots | 44 (`L01` to `L44`), each 18 to 45 whole tonnes, about 4 km around a random village |
| Season | 16 days. Day 0 is 20 October 2026 |
| Ready day | Bell curve, mean 4, spread 2.6, kept within day 0 to 9 |
| Sow-by day | Ready day plus 4 to 8 days, day 15 at the latest |
| Call order | Sorted by ready day plus a random shift of up to 2 days either way |
| Baler | 45 tonnes a day, random start point |
| Truck | 9 tonnes a trip, 10 hours a day, 25 km/h, 1 hour a trip to load and unload |
| Pellet plant | 70 tonnes a day, 750 in total |
| Power plant | 60 tonnes a day, 550 in total |
| Paper mill | 45 tonnes a day, 400 in total |
| Few machines | 2 balers, 4 trucks |
| Just enough machines (default) | 3 balers, 5 trucks |
| Enough machines | 4 balers, 7 trucks |

**Distance:** straight line × 1.3. Trips = tonnes ÷ 9, rounded up. Truck distance = 2 × trips × distance to the buyer. Baler distance = start point through its lots day by day, nearest lot first, no return trip. Total travel = truck plus baler distance.

## Planning rules

**Limits for every plan:**

1. Each collected lot is packed once and lifted once.
2. Ready day ≤ pack day ≤ lift day ≤ sow-by day.
3. A baler packs at most 45 tonnes a day, and nothing on a stopped day.
4. Truck hours in a day ≤ trucks × 10.
5. Each buyer stays within its daily and total limits.

**The plan checker** tests these limits and recalculates the results with its own code. A plan that fails is never shown.

**The two manual plans** use the same day-by-day method. Only the order differs: by call order, or by nearest sow-by day (larger lots first on a tie).

1. Take the ready lots in order. Give each one the nearest baler with room that day.
2. Take the packed lots in order (first-call-first: earliest packed first). Send each to the nearest buyer with room, if truck hours allow.
3. A lot packed but not lifted by its sow-by day is **not collected**.

**Our plan** uses OR-Tools CP-SAT. It solves one goal, locks that result, then solves the next:

| Order | First plan | Repair |
| --- | --- | --- |
| 1 | Least straw left | Fewest broken dates |
| 2 | Least truck distance | Least straw left |
| 3 | Shorter baler routes, by moving and swapping lots | Least truck distance |
| 4 | | Shorter baler routes, by moving and swapping lots |

- Use 2 workers and random seed 1. Split `SOLVER_SECONDS` evenly across the solver goals. Limit the baler route step to half a second.
- Start from the urgent-first plan as a hint.
- For the first plan, if a manual plan leaves less straw than the solver result, use that manual plan.
- Say "proved best" only when goal 1 of the first plan ends as `OPTIMAL`. Otherwise say "best plan found in the time limit".

**The farmer's date** is lift day + 1, but never after the sow-by day. The extra day absorbs a small delay.

**Early no, first cause that fits:** no baler free, no truck free, buyers full, not enough time.

**Repair after a baler stops:**

1. Keep every lot lifted before the stop day.
2. For lots packed but not lifted, keep the packing and plan the lift again.
3. Plan all other lots again, including those that got an early no.
4. A date **holds** if the new lift day is on or before the farmer's date. The farmer sees no change.
5. If not, the lot gets a **moved** date or an **early no**.
6. If the repair fails, keep the old plan and show an error.

## API

| Call | What it does |
| --- | --- |
| `GET /api/health` | Solves a tiny model and returns `OPTIMAL` |
| `POST /api/seasons` | Makes a season. Body: `{"level":"TIGHT"}`, or `FEW` or `ENOUGH` |
| `GET /api/seasons/{id}` | Returns the lots, machines, buyers, plans, dates and stops |
| `POST /api/seasons/{id}/plans` | Makes all three plans |
| `POST /api/seasons/{id}/dates` | Gives the dates and early nos |
| `POST /api/seasons/{id}/stops` | Stops a baler and repairs. Body: `{"balerId":"B1","fromDay":5,"days":4}` |
| `GET /api/farmer/{token}` | Returns one farmer's date |

- Every `POST` returns the full season, so the board always has one source of data.
- A season moves from `DRAFT` to `PLANNED` to `ISSUED`. An action in the wrong state returns 409.
- Stops: `fromDay` 1 to 14, `days` 1 to 7, one stop per baler.
- Errors have a `code` and a plain message: 400 bad input, 404 not found, 409 wrong state, 503 solver busy for more than 30 seconds.
- Season IDs are random UUIDs. Farmer tokens are 16 random bytes.
- Keep at most 500 seasons in memory. Remove the oldest first.
- Every non-API path without a file returns `index.html`, so page links work after a refresh.

## Screens

| Screen | Path | Contents |
| --- | --- | --- |
| Start | `/` | Name, one sentence, machine level, one button, a large calendar page |
| Board | `/season/:id` | Map on the left. Results, plan switch, lot list and actions on the right. Day strip below |
| Race | `/season/:id/race` | First-call-first and ours side by side, one Play button, straw left and km counting up. A tab swaps in urgent-first |
| Farmer | `/f/:token` | One calendar page with the date, then "Baler comes" and "Truck comes". Checks for changes every 3 seconds |

- The board shows one main button at a time: **Make the plan**, then **Give the dates**.
- The largest number on the board is **Straw not collected**.
- Clicking a baler opens a small panel with the stop day (the day shown on the strip, at least day 1) and length (4 days by default).
- The lot list has the same facts as the map, so the map is never the only way to read them.
- While a solve runs, show "Making the plan. This takes a few seconds."
- Show "Mock data" on every screen.
- If our plan travels further or ties on straw, show that plainly.

## Look and motion

The idea is an Indian wall calendar: the farmer receives one page with one date. Everything else stays quiet.

| Colour | Hex | Use |
| --- | --- | --- |
| Night green | `#14452F` | Headings, calendar top |
| Leaf green | `#2E7D4F` | Main button |
| Straw | `#F2B01E` | Selection, urgent lots |
| Ember | `#C23B20` | Stopped baler, errors |
| Soil | `#8A5A34` | Cleared field |
| Mist | `#EAF3EC` | Map ground |
| Ink | `#1B2A1F` | Text |

Font: Mukta for everything. It covers English and Hindi. Buttons are at least 44 px high.

Each lot state has a colour **and** a pattern:

| State | Picture |
| --- | --- |
| Growing | Pale green, plain |
| Ready | Pale straw, short lines |
| Urgent (2 days or fewer left) | Bright straw, red outline |
| Packed | Pale straw, three bales |
| Clear | Soil brown, white tick |
| Missed | Grey, diagonal lines, white cross |

Only three things get special motion:

1. **Page tear:** the calendar page tears off when a farmer's date moves.
2. **Season play:** the race plays 16 days in 12 seconds.
3. **Stamp:** each date that holds gets a stamp after a repair.

With reduced motion on, show the end state and move the race one day at a time.

## Farmer text

| English | Hindi |
| --- | --- |
| Your field will be empty by this date. | आपका खेत इस तारीख तक खाली हो जाएगा। |
| Baler comes | बेलर आएगा |
| Truck comes | ट्रक आएगा |
| Your date did not change. | आपकी तारीख वही है। |
| Your date changed. | आपकी तारीख बदल गई है। |
| We cannot remove the straw in time this season. | हम इस बार समय पर पराली नहीं उठा सकते। |
| Ask your centre about a Super Seeder today. | आज ही केंद्र से सुपर सीडर के बारे में पूछें। |
| This is mock data. | यह नमूना डेटा है। |

## Demo

The judging slot is 5 to 7 minutes.

1. Say the problem: "A farmer who burns knows the field is empty tonight. A farmer who waits for a machine does not."
2. Open the season and make the plan.
3. Race the plans. Then show the urgent-first tab, so the comparison is fair.
4. Give the dates. Ask a judge to scan the QR code: "You are now the farmer."
5. Ask a judge to pick a baler. Stop it from day 5 for 4 days.
6. Read out the real result: "{n} of {m} dates hold."
7. Show how it is built: one app, one solver, one separate checker.
8. State the limits and the next step: one real block for one season.

Before the call, open the live URL, make a plan in a second tab, and keep the video ready.

Likely questions:

- **Is this new?** "Farm machine schedulers exist. We did not find one that promises an empty-field date and protects it in a repair."
- **Is the comparison fair?** "All plans use the same machines and limits, and we also compare with a good manual method."
- **Why no database?** "The data is mock and temporary. Storage sits behind one interface, so a database can replace it."

## Submission checklist

- `HyperLearningTech` is invited to the private repo, and all commits are pushed.
- The initial PPT is submitted. If it names a different stack, the README explains the change.
- The live URL opens on a phone using mobile data, and is sent through its form.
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
