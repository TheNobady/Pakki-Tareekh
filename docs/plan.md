# Pakki Tareekh: Implementation Plan

| Item | Value |
| --- | --- |
| Problem statement | HLT-WM-10, Crop Residue Collection Scheduling |
| Track | Waste Management |
| Code stop | 27 December 2026, 20:30 IST |
| Official freeze | 27 December 2026, 22:00 IST |
| Language style | ASD-STE100 style: short sentences, active voice, one instruction in each sentence |

This plan makes all product and engineering decisions. Do not open a decision again unless a gate fails. Section 21 gives the action for each failed gate.

**Contents**

- Part A, Product: 1 Goal · 2 Rules · 3 Score plan · 4 Scope · 5 Users and journey
- Part B, High-Level Design (HLD): 6 Stack · 7 Architecture · 8 Hosting
- Part C, Low-Level Design (LLD): 9 Data · 10 Planner · 11 API · 12 Backend · 13 Frontend
- Part D, UI/UX: 14 Visual system · 15 Screens · 16 Motion and icons · 17 Words
- Part E, Implementation Technical Design (ITD): 18 Tasks · 19 GitHub · 20 Tests · 21 Gates and cuts · 22 Demo · 23 Submission · 24 Sources

---

# Part A: Product

## 1. Goal

Pakki Tareekh gives each farmer one date. The field is empty on or before that date.

A field is empty when a baler packed the straw **and** a truck removed it. If the system cannot give a date, it tells the farmer early.

**The sentence for the judges:** "Other tools book a machine. We give a date, and we keep it when a machine breaks."

### Terms

Use only these words in the code, the screens, and the presentation.

| Term | Meaning |
| --- | --- |
| Lot | The straw of one field group in one village |
| Ready day | The first day when a baler can work on the lot |
| Sow-by day | The last day when a truck can remove the straw |
| Clear-by date | The date that the farmer receives |
| Early no | A message that says that the system cannot serve the lot |
| Phone-order plan | Manual plan 1. The first call gets the first machine |
| Urgent-first plan | Manual plan 2. The lot with the nearest sow-by day gets the first machine |
| Our plan | The plan that the solver makes |
| Repair | A new plan after a machine stops |

## 2. Rules that control the build

| Rule | Decision in this plan |
| --- | --- |
| Templates and boilerplate are prohibited. Standard frameworks and libraries are permitted. | Write each project file by hand. Do not use Spring Initializr, `create vite`, `shadcn init -t`, or shadcn blocks. |
| UI kits are not in the rules. | Use single shadcn components only. Write this in the README. |
| AI tools are permitted. | Record the use of AI in the README. Each member must be able to explain the code of that member. |
| Work from before kickoff is prohibited. | Do not use the code or the numbers from the earlier planning study. Make all numbers again with the new code. |
| Artificial commits are prohibited. | Make a commit only when a task step is complete. |
| The project must be software only. | Do not use sensors or devices. |
| The brief permits mock transactions only. | Show the label "Mock data" on each screen. Do not add payments. |

## 3. Score plan

### Rubric (100 points)

| Area | Points | How this plan gets the points |
| --- | --- | --- |
| GitHub progress | 25 | 27 tasks with one issue each, real commits from each member, five gates |
| Live presentation | 20 | The race, the broken baler, and the phone of the judge (Section 22) |
| Working product | 15 | One full journey with no dead end (Section 5) |
| Live deployment | 10 | Live URL from 03:30, no login, recorded data if the server stops |
| Technical implementation | 10 | Solver, independent plan checker, validation, clear errors |
| Problem understanding | 5 | Bale **and** lift, sow-by limit, buyer limit, early no |
| Innovation | 5 | The date is the unit of the plan, and repair protects the dates |
| Practical impact | 5 | Tonnes and kilometres for 30 mock seasons, against two manual plans |
| Documentation | 5 | README, diagrams, and this plan |

### Awards

| Award | Priority | What the judge must see |
| --- | --- | --- |
| Waste Management | 1 | "Straw not collected" is the largest number on the main screen |
| Best UI/UX | 2 | Clear journey, three languages, keyboard use, patterns with colours |
| Best Innovation and Uniqueness | 3 | Break a baler live. The dates hold |
| Most Critical Need and Impact | 4 | The farmer view, the early no, and honest limits |
| Climate Action | 5 | Straw that is collected is straw that is not burned in the field. Do not claim a carbon value |
| Top 5 overall | Result | All rubric areas above |

The rubric gives no separate points for UI/UX. UI/UX has its own award, and it also helps the demo (8), the accessibility evidence (5), and the user journey (4).

## 4. Scope

### P0: necessary

| ID | Feature |
| --- | --- |
| F1 | Open a mock season with one click. Select one of three machine levels |
| F2 | Season board with a drawn map, a day strip, and a lot list |
| F3 | Add a lot, and remove a lot |
| F4 | Make three plans: phone-order, urgent-first, and our plan |
| F5 | Race: play the phone-order plan and our plan side by side |
| F6 | Give the clear-by dates. Show each early no with its cause |
| F7 | Farmer view in English, Hindi, and Punjabi, with a QR code |
| F8 | Stop a baler. Repair the plan. Show the dates that hold |

### P1: only after Gate 4

| Order | ID | Feature |
| --- | --- | --- |
| 1 | F9 | Results page for 30 mock seasons |
| 2 | F10 | Text job sheet for operators (ASCII) |
| 3 | F11 | "What helps most?": test one more baler, one more truck, or more buyer capacity |
| 4 | F12 | "Listen" button in the farmer view |

### Not in this project

Login, payments, real SMS, real village names, map tiles, live traffic, weather data, yield prediction, a chat assistant, dark mode, and a native mobile app.

## 5. Users and journey

| User | Screen | Need |
| --- | --- | --- |
| Coordinator (primary) | Board, Race | Make a plan and keep the dates |
| Farmer | Farmer view | Know the date. No login |
| Baler and truck operator | Job sheet | Know the work for each day |
| Buyer | Board panel | See the straw that arrives each day |

**The full journey**

1. The coordinator opens the start page and selects **Open a mock season**.
2. The board shows 44 lots, 3 balers, 5 trucks, and 3 buyers.
3. The coordinator adds one lot (optional).
4. The coordinator selects **Make the plan**. Three plans are ready in 10 seconds or less.
5. The coordinator selects **Race the plans**. The two maps play the season.
6. The coordinator selects **Give the dates**.
7. The farmer scans the QR code and sees the clear-by date.
8. The coordinator selects a baler and then **Stop this baler**.
9. The system repairs the plan. The board shows the number of dates that hold.
10. The farmer view changes in 3 seconds or less, if the date changed.

---
# Part B: High-Level Design (HLD)

## 6. Stack

### Recommended framework for a fast prototype

**React 19 + Vite + shadcn/ui for the screens, and Spring Boot with plain SQL for the API.**

- Vite starts quickly and has few files to write by hand.
- shadcn/ui gives accessible controls. Thus, the team can use its time on the map and the motion.
- Spring Boot and OR-Tools agree with the PPT for the kickoff form.
- Plain SQL with `JdbcClient` needs less knowledge than JPA. It is also easy to explain to a judge.

A Next.js project in one language has a faster start. This plan does not use it, because the solver needs a server with a constant CPU, and because the PPT says Java.

### Versions

Do not change a version after Gate 1.

| Part | Technology | Version |
| --- | --- | --- |
| Language, web | TypeScript | 7.1.2 |
| UI library | React and React DOM | 19.3.1 |
| Build tool | Vite, `@vitejs/plugin-react` | 8.4.6, 6.4.0 |
| Styles | Tailwind CSS, `@tailwindcss/vite` | 4.3.5 |
| Controls | shadcn CLI, Radix base | 4.24.1 |
| Motion | `motion` (the new name of Framer Motion) | 15.0.3 |
| Lottie player | `@lottiefiles/dotlottie-react` | 0.22.5 |
| Animated icons | `generative-icons` CLI | 0.1.2 |
| Static icons | `lucide-react` | 1.96.0 |
| Server data | `@tanstack/react-query` | 5.108.10 |
| Local state | `zustand` | 5.1.1 |
| Routes | `react-router` | 8.5.5 |
| Messages | `sonner` | 2.0.8 |
| QR code | `qrcode.react` | Latest at install. Then lock it |
| Fonts | `@fontsource/mukta`, `@fontsource/mukta-mahee` | 6.0.0 |
| Web tests | Vitest, Playwright | 5.1.2, 1.66.1 |
| Language, API | Java (Temurin) | 21 |
| API framework | Spring Boot | 4.1.3 |
| Solver | `com.google.ortools:ortools-java` | 9.14.6206 |
| Database | PostgreSQL | The Railway default |
| Database changes | Flyway | From the Spring Boot BOM |
| API tests | JUnit 5, AssertJ | From the Spring Boot BOM |

### Reference tools: how to use each one

| Reference | Decision | Use |
| --- | --- | --- |
| Lottie Creator MCP | Use | Make two special animations: a baler that stops, and a field that becomes clear |
| generativeicons.com | Use | Six animated icons (Section 16) |
| Framer Motion | Use as `motion` | All movement of screens, numbers, and the calendar |
| shadcn | Use | 11 controls (Section 13). No blocks |
| ASCII art | Use for one real function | The text job sheet. It prints on all printers and opens on all phones |

## 7. Architecture

```mermaid
flowchart LR
  C[Coordinator browser] --> V[Vercel: React app]
  F[Farmer phone] --> V
  V -->|/api rewrite| A[Railway: Spring Boot API]
  A --> J[Job queue: one worker]
  J --> S[Planner: OR-Tools CP-SAT]
  S --> K[Plan checker]
  K --> D[(PostgreSQL)]
  A --> D
  V -.->|if the API stops| R[Recorded season JSON]
```

### Architecture decisions

| No. | Decision | Reason |
| --- | --- | --- |
| 1 | One API service. No microservices | Four persons have 20 hours |
| 2 | The solver runs in a job. The browser reads the job each 500 ms | No long HTTP request. Polling is easier to repair than a stream |
| 3 | One solver worker. The queue holds 10 jobs maximum | The host has 1 GB of memory |
| 4 | A separate checker tests each plan | A solver error cannot reach a farmer |
| 5 | Vercel sends `/api/*` to Railway | One origin. CORS is not necessary |
| 6 | Each visitor gets a new season | Two judges cannot change the same data |
| 7 | No login. The season ID is a random UUID | A judge can start immediately |
| 8 | The team draws the map in SVG. No map tiles | The villages are mock. The map has no external service that can stop |
| 9 | The app has a recorded season | The demo continues if the API stops |

### Main sequence: stop a baler

```mermaid
sequenceDiagram
  participant W as Web app
  participant A as API
  participant Q as Job worker
  participant P as Planner
  participant D as Database
  W->>A: POST disruptions
  A->>D: Save the disruption and the job
  A-->>W: 202 and jobId
  Q->>P: Repair from the stop day
  P->>P: Keep dates, then tonnes, then km
  P->>P: Check the plan
  P->>D: Save the plan and the promises
  W->>A: GET job each 500 ms
  A-->>W: DONE and planId
  W->>A: GET season
  A-->>W: Dates that hold
```

### Season states

```mermaid
stateDiagram-v2
  [*] --> DRAFT
  DRAFT --> PLANNED: make the plan
  PLANNED --> DRAFT: change a lot
  PLANNED --> ISSUED: give the dates
  ISSUED --> ISSUED: stop a baler and repair
```

After the state is `ISSUED`, the user cannot add or remove a lot.

## 8. Hosting

| Part | Host | Settings |
| --- | --- | --- |
| Web app | Vercel, Hobby plan | Root folder `web`, build `npm run build`, output `dist` |
| API | Railway, trial | Root folder `api`, Dockerfile, health path `/actuator/health` |
| Database | Railway PostgreSQL | Same project as the API, private network |
| Second path | Cloudflare Tunnel from the laptop of member B | Use it only if Gate 1 fails |

**Why Railway:** Its documents say that the trial gives 1 GB of memory, needs no card, and does not sleep. Render Free has 512 MB and stops after 15 minutes with no traffic. Hugging Face needs a paid plan to create a Docker Space.

**First check (do this at 00:30):** Connect GitHub to Railway. Railway checks the account automatically. If the project page does not permit a deployment, go directly to the Cloudflare Tunnel.

### Environment variables

| Name | Where | Value |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | Railway | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}` |
| `SPRING_DATASOURCE_USERNAME` | Railway | `${{Postgres.PGUSER}}` |
| `SPRING_DATASOURCE_PASSWORD` | Railway | `${{Postgres.PGPASSWORD}}` |
| `JAVA_TOOL_OPTIONS` | Railway | `-Xmx384m -XX:MaxMetaspaceSize=160m` |
| `SOLVER_STAGE_SECONDS` | Railway | `3` |
| `SOLVER_WORKERS` | Railway | `2` |

The API reads the `PORT` variable from Railway: `server.port=${PORT:8080}`.

### `web/vercel.json`

```json
{
  "rewrites": [
    { "source": "/api/:path*", "destination": "https://API-HOST.up.railway.app/api/:path*" },
    { "source": "/(.*)", "destination": "/index.html" }
  ]
}
```

Replace `API-HOST` with the Railway domain at Gate 1. Vercel sends real files before it uses the rewrites.

### `api/Dockerfile`

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:21-jre-jammy
RUN useradd -r app
COPY --from=build /src/target/api.jar /app/api.jar
USER app
ENTRYPOINT ["java","-jar","/app/api.jar"]
```

Do not use an Alpine image. The OR-Tools native files need `glibc`.

---
# Part C: Low-Level Design (LLD)

## 9. Data

### Entity diagram

```mermaid
erDiagram
  SEASON ||--o{ LOT : has
  SEASON ||--o{ BALER : has
  SEASON ||--o{ BUYER : has
  SEASON ||--o{ PLAN : has
  SEASON ||--o{ DISRUPTION : has
  SEASON ||--o{ JOB : has
  PLAN ||--o{ PLAN_ITEM : has
  LOT ||--o| PROMISE : gets
```

### `V1__init.sql`

```sql
create table season (
  id uuid primary key,
  scenario text not null check (scenario in ('ENOUGH','TIGHT','SHORTAGE')),
  state text not null check (state in ('DRAFT','PLANNED','ISSUED')),
  seed int not null,
  start_date date not null,
  days int not null default 16,
  trucks int not null check (trucks between 1 and 12),
  active_plan_id uuid,
  created_at timestamptz not null default now()
);
create table lot (
  id uuid primary key,
  season_id uuid not null references season on delete cascade,
  code text not null,
  village text not null,
  lat double precision not null,
  lng double precision not null,
  tonnes int not null check (tonnes between 5 and 45),
  ready_day int not null,
  sow_by_day int not null,
  call_rank int not null,
  unique (season_id, code),
  check (ready_day >= 0 and sow_by_day >= ready_day)
);
create table baler (
  id uuid primary key,
  season_id uuid not null references season on delete cascade,
  code text not null,
  lat double precision not null,
  lng double precision not null,
  tonnes_per_day int not null
);
create table buyer (
  id uuid primary key,
  season_id uuid not null references season on delete cascade,
  name text not null,
  lat double precision not null,
  lng double precision not null,
  tonnes_per_day int not null,
  tonnes_total int not null
);
create table plan (
  id uuid primary key,
  season_id uuid not null references season on delete cascade,
  kind text not null check (kind in ('PHONE','URGENT','OURS','REPAIR')),
  uncollected_t int not null,
  truck_km numeric(9,1) not null,
  baler_km numeric(9,1) not null,
  proven_best boolean not null,
  solve_ms int not null,
  created_at timestamptz not null default now()
);
create table plan_item (
  plan_id uuid not null references plan on delete cascade,
  lot_id uuid not null references lot on delete cascade,
  baler_id uuid references baler,
  bale_day int,
  buyer_id uuid references buyer,
  lift_day int,
  refuse_cause text check (refuse_cause in ('NO_BALER','NO_TRUCK','BUYER_FULL','NO_TIME')),
  primary key (plan_id, lot_id),
  check ((lift_day is not null and refuse_cause is null)
      or (lift_day is null and refuse_cause is not null))
);
create table promise (
  lot_id uuid primary key references lot on delete cascade,
  token text not null unique,
  status text not null check (status in ('PROMISED','HELD','MOVED','REFUSED')),
  first_day int,
  current_day int,
  updated_at timestamptz not null default now()
);
create table disruption (
  id uuid primary key,
  season_id uuid not null references season on delete cascade,
  baler_id uuid not null references baler,
  from_day int not null,
  days int not null check (days between 1 and 7),
  created_at timestamptz not null default now()
);
create table job (
  id uuid primary key,
  season_id uuid not null references season on delete cascade,
  type text not null check (type in ('PLAN','REPAIR','WHAT_IF')),
  status text not null check (status in ('QUEUED','RUNNING','DONE','FAILED')),
  stage text,
  best_uncollected_t int,
  result jsonb,
  error text,
  created_at timestamptz not null default now()
);
create index on lot (season_id);
create index on plan (season_id, kind);
create index on job (season_id, created_at);
```

### Mock season generator

Use `new java.util.Random(seed)`. The same seed must always give the same season.

| Value | Rule |
| --- | --- |
| Area | 45 km × 45 km. South-west corner: latitude 30.00, longitude 75.40 |
| Villages | 6 centres. Uniform position, 5 km to 40 km from each area side |
| Village names | Invented: Keharpur, Sonkhera, Neelwal, Jandgarh, Motipind, Rattanwas |
| Lots | 44. Select a village at random. Gaussian offset, 4 km standard deviation. Keep the lot in the area |
| Lot code | `L01` to `L44` |
| Tonnes | Uniform integer, 18 to 45 |
| Ready day | `int(gaussian(4, 2.6))`, limited to 0 to 9 |
| Sow-by day | Ready day + uniform 4 to 8, limited to 15 |
| Call rank | Sort by ready day + uniform(-2, 2) |
| Balers | 45 tonnes each day. Uniform start position |
| Trucks | 9 tonnes each trip, 10 hours each day, 25 km/h, 1 hour to load and unload |
| Buyers | Pellet plant (70 t/day, 750 t), Power plant (60 t/day, 550 t), Paper mill (45 t/day, 400 t) |
| Day 0 | 20 October 2026 |
| Seed | `10`, from HLT-WM-10. Do not search for a better seed |

| Machine level | Balers | Trucks | Screen name |
| --- | --- | --- | --- |
| `ENOUGH` | 4 | 7 | Enough machines |
| `TIGHT` (default) | 3 | 5 | Few machines |
| `SHORTAGE` | 2 | 4 | Very few machines |

### Distance and time

- Distance = haversine distance × 1.3.
- Trips = `ceil(tonnes / 9)`.
- Truck distance for a lot = 2 × trips × distance from the lot to the buyer.
- Truck hours for a lot = truck distance / 25 + trips × 1.
- Baler distance = the path from the start position through all lots, day by day. In one day, go to the nearest lot first. Do not add a return trip.
- Total travel = truck distance + baler distance.

## 10. Planner

### Interfaces

```java
public record PlanRequest(SeasonData season, Set<BalerDay> stopped, int fromDay,
                          List<Assignment> fixed, Map<UUID, BaleSlot> baled,
                          Map<UUID, Integer> promises) {}
public record Assignment(UUID lotId, UUID balerId, int baleDay, UUID buyerId, int liftDay) {}
public record BaleSlot(UUID balerId, int baleDay) {}
public record BalerDay(UUID balerId, int day) {}
public record PlanResult(List<Assignment> assignments, Map<UUID, RefuseCause> refused,
                         Map<UUID, BaleSlot> baledNotLifted, Metrics metrics, boolean provenBest, long solveMs) {}
public interface Planner { PlanResult plan(PlanRequest request, ProgressListener listener); }
```

Classes: `PhoneOrderPlanner`, `UrgentFirstPlanner`, `CpSatPlanner`, `BalerRouteImprover`, `PlanChecker`, `RefuseCauseFinder`.

### Manual planners

The two manual planners use the same procedure. Only the sort order is different.

For each day from `fromDay` to the last day:

1. Make a list of ready lots that are not baled and are not after the sow-by day.
2. Sort the list. Phone-order uses the call rank. Urgent-first uses the sow-by day, then the larger tonnes.
3. For each lot, select the nearest baler that has sufficient capacity on that day. If there is no baler, go to the next lot.
4. Make a list of baled lots that a truck did not lift. Phone-order sorts by the bale day, then the call rank. Urgent-first sorts by the sow-by day.
5. For each baled lot, try the nearest buyer first. Use the buyer if the daily limit, the total limit, and the truck hours permit it.

A lot that is baled but not lifted before its sow-by day is **not collected**.

### Our planner: the CP-SAT model

| Variable | Value 1 means |
| --- | --- |
| `x[i,b,t]` | Baler `b` packs lot `i` on day `t` |
| `y[i,k,s]` | Trucks move lot `i` to buyer `k` on day `s` |
| `z[i]` | The plan collects lot `i` |

Make a variable only if the day is from the ready day to the sow-by day. Do not make `x` for a day when the baler is stopped.

| No. | Limit |
| --- | --- |
| L1 | For each lot: sum of `x` = `z`, and sum of `y` = `z` |
| L2 | For each lot: bale day ≤ lift day |
| L3 | For each baler and day: tonnes ≤ 45 |
| L4 | For each day: truck hours ≤ trucks × 10. Use integers: hours × 100, rounded up |
| L5 | For each buyer and day: tonnes ≤ daily limit |
| L6 | For each buyer: tonnes ≤ total limit |

**Order of goals.** Solve one goal. Then add its result as a limit, and solve the next goal.

| Step | First plan | Repair |
| --- | --- | --- |
| 1 | Minimum tonnes not collected | Minimum number of broken dates |
| 2 | Minimum truck distance | Minimum tonnes not collected |
| 3 | Shorter baler route (local search) | Minimum truck distance |
| 4 | Not applicable | Shorter baler route (local search) |

**Why dates come first in a repair.** A planning test compared the two orders for 20 mock repairs. With dates first, fewer dates broke. The cost was 1 to 3 more tonnes in a season of approximately 1,390 tonnes.

**Solver settings**

- `num_workers = 2`, `random_seed = 1`, and `max_time_in_seconds = 3` for each step.
- Give the urgent-first plan to the solver as a hint. Between steps, give the last result as the hint.
- Keep a result with the status `OPTIMAL` or `FEASIBLE`.
- Set `provenBest` to true only if step 1 has the status `OPTIMAL`.
- If there is no result, or if urgent-first collects more tonnes, use the urgent-first plan.
- Do not apply the last rule to a repair. For a repair, compare the broken dates first and then the tonnes.

**Baler route improver**

1. Try to move each lot to a different baler or bale day.
2. Try to swap the bale slots of two lots.
3. Keep a change only if all limits are satisfied and the baler distance decreases.
4. Stop when no change helps, or after 500 ms.

### Clear-by date

`clearByDay = min(liftDay + 1, sowByDay)`

The extra day is a safety day. A small delay does not break the date.

### Repair

1. Read the stop day, `fromDay`.
2. Keep each lot with `liftDay < fromDay`. Do not change it.
3. For a lot with `baleDay < fromDay ≤ liftDay`, keep the bale slot. Plan the lift again.
4. Plan all other lots again, which includes the lots that got an early no.
5. Subtract the capacity of the kept lots from the limits of the balers, trucks, and buyers.
6. A date holds if the new lift day ≤ the clear-by day.
7. If the date holds, set the status to `HELD`. Do not change the date.
8. If the lot has a later lift day, set the status to `MOVED`. Calculate the new clear-by day.
9. If the lot has no lift day, set the status to `REFUSED`.
10. If a refused lot now has a lift day, set the status to `PROMISED`.

### Cause of an early no

Use the first true condition, for the days from the ready day to the sow-by day:

1. No baler has sufficient free capacity on any day: `NO_BALER`.
2. The free truck hours are not sufficient on any day: `NO_TRUCK`.
3. No buyer has sufficient free capacity on any day: `BUYER_FULL`.
4. All other conditions: `NO_TIME`.

### Plan checker

The checker calculates L1 to L6 and the metrics again. It must not use code from the planners. For a repair, it also tests that no baler works on a stopped day. If one limit fails, set the job to `FAILED` and save no plan.

### "What helps most?" (P1)

Run step 1 three times, for 3 seconds each: one more baler, one more truck, and 20 t/day more for each buyer. Show the tonnes that each change adds.

## 11. API

All paths start with `/api`. All bodies are JSON, but the job sheet is text.

| Method and path | Use | Success |
| --- | --- | --- |
| `POST /seasons` | Make a mock season. Body: `{"scenario":"TIGHT"}` | 201, `SeasonView` |
| `GET /seasons/{id}` | Read all board data | 200, `SeasonView` |
| `POST /seasons/{id}/lots` | Add a lot | 201, `Lot` |
| `DELETE /seasons/{id}/lots/{lotId}` | Remove a lot | 204 |
| `POST /seasons/{id}/plans` | Make the three plans | 202, `{"jobId"}` |
| `GET /jobs/{jobId}` | Read the job | 200, `JobView` |
| `GET /plans/{planId}` | Read one plan | 200, `PlanView` |
| `POST /seasons/{id}/promises` | Give the dates | 200, `SeasonView` |
| `POST /seasons/{id}/disruptions` | Stop a baler and repair | 202, `{"jobId"}` |
| `POST /seasons/{id}/what-if` | P1. Find what helps most | 202, `{"jobId"}` |
| `GET /farmer/{token}` | Read one farmer date | 200, `FarmerView` |
| `GET /seasons/{id}/job-sheet?day=5` | P1. Text job sheet | 200, `text/plain` |
| `GET /solver-check` | Solve a model with two variables | 200, `{"status":"OPTIMAL"}` |

### Types

Put these types in `web/src/api/types.ts` first. The Java records must have the same names.

```ts
type Day = number; // 0 = startDate
interface SeasonView {
  id: string; scenario: 'ENOUGH' | 'TIGHT' | 'SHORTAGE';
  state: 'DRAFT' | 'PLANNED' | 'ISSUED';
  startDate: string; days: number; trucks: number;
  lots: Lot[]; balers: Baler[]; buyers: Buyer[];
  plans: PlanSummary[]; activePlanId: string | null;
  promises: PromiseView[]; disruptions: Disruption[];
  latestJobId: string | null;
}
interface Lot { id: string; code: string; village: string; lat: number; lng: number;
  tonnes: number; readyDay: Day; sowByDay: Day; }
interface Baler { id: string; code: string; lat: number; lng: number; tonnesPerDay: number; }
interface Buyer { id: string; name: string; lat: number; lng: number;
  tonnesPerDay: number; tonnesTotal: number; }
interface PlanSummary { id: string; kind: 'PHONE' | 'URGENT' | 'OURS' | 'REPAIR';
  uncollectedT: number; totalKm: number; truckKm: number; balerKm: number;
  provenBest: boolean; solveMs: number; }
interface PlanView extends PlanSummary { items: PlanItem[]; }
interface PlanItem { lotId: string; balerId: string | null; baleDay: Day | null;
  buyerId: string | null; liftDay: Day | null;
  refuseCause: 'NO_BALER' | 'NO_TRUCK' | 'BUYER_FULL' | 'NO_TIME' | null; }
interface PromiseView { lotId: string; token: string;
  status: 'PROMISED' | 'HELD' | 'MOVED' | 'REFUSED';
  firstDay: Day | null; currentDay: Day | null; }
interface Disruption { id: string; balerId: string; fromDay: Day; days: number; }
interface JobView { id: string; type: 'PLAN' | 'REPAIR' | 'WHAT_IF';
  status: 'QUEUED' | 'RUNNING' | 'DONE' | 'FAILED';
  stage: string | null; bestUncollectedT: number | null;
  result: unknown | null; error: string | null; }
interface FarmerView { lotCode: string; village: string; tonnes: number;
  status: PromiseView['status']; clearByDate: string | null; firstDate: string | null;
  baleDate: string | null; liftDate: string | null; refuseCause: PlanItem['refuseCause']; }
```

### Validation and errors

| Condition | Status | `code` |
| --- | --- | --- |
| A field is missing or out of its limits | 400 | `INVALID_INPUT` |
| The ID or the token does not exist | 404 | `NOT_FOUND` |
| The action is not permitted in this state | 409 | `WRONG_STATE` |
| A job for this season is in operation | 409 | `JOB_RUNNING` |
| The queue has 10 jobs | 429 | `QUEUE_FULL` |
| One IP address makes more than 10 seasons in 1 minute | 429 | `TOO_MANY` |

- Use the Spring `ProblemDetail` format and add `code`.
- Lot limits: 5 to 45 tonnes, a position in the area, and `0 ≤ readyDay ≤ sowByDay ≤ 15`.
- A season has 60 lots maximum.
- Disruption limits: `fromDay` 1 to 14, `days` 1 to 7, and one disruption for each baler.

## 12. Backend

```text
api/src/main/java/in/pakkitareekh/
  ApiApplication.java
  season/      SeasonController  SeasonService  SeasonRepository  SeasonGenerator
  plan/        PlanController    PlanRepository  Metrics  DistanceTable
  planner/     Planner  PhoneOrderPlanner  UrgentFirstPlanner  CpSatPlanner
               BalerRouteImprover  PlanChecker  RefuseCauseFinder
  job/         JobController  JobService  JobRepository
  promise/     PromiseService  PromiseRepository  FarmerController
  disruption/  DisruptionController  RepairService
  jobsheet/    JobSheetController  JobSheetRenderer
  benchmark/   BenchmarkRunner
  common/      ApiErrorHandler  RateLimiter  SecurityHeadersFilter
```

- Write `pom.xml` by hand. The parent is `spring-boot-starter-parent` 4.1.3. The final name is `api`.
- Starters: `webmvc`, `jdbc`, `validation`, `flyway`, `actuator`. Also add `flyway-database-postgresql`, `postgresql`, and `ortools-java`.
- Call `Loader.loadNativeLibraries()` one time, in the constructor of `CpSatPlanner`.
- `JobService` uses `ThreadPoolExecutor(1, 1, 0, SECONDS, new ArrayBlockingQueue<>(10))`.
- At start, set all `QUEUED` and `RUNNING` jobs to `FAILED`, with the text "The server started again."
- `CpSolverSolutionCallback` writes `best_uncollected_t` a maximum of one time each 300 ms.
- Save a plan, its items, and its promises in one transaction.
- Token: 16 random bytes from `SecureRandom`, in URL-safe Base64.
- Headers: `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`.
- Use parameters in all SQL. Do not write personal data to the database or the log.
- `--benchmark=30` runs seeds 1 to 30 for each machine level and writes `benchmark.json`. Then the program stops.

## 13. Frontend

```text
web/src/
  main.tsx  routes.tsx  index.css
  api/        client.ts  types.ts  hooks.ts  recorded.ts
  state/      clock.ts  language.ts
  lib/        lotState.ts  project.ts  format.ts
  components/ ui/ (shadcn)
              FieldMap  DayStrip  Counter  CalendarTile  LotList  LotForm
              PlanSwitch  SolveOverlay  StopBalerSheet  RepairResult
              QrCard  MotionIcon  MockBadge  ErrorState
  screens/    Start  Board  Race  Farmer  JobSheet  Results
  words/      en.ts  hi.ts  pa.ts
```

| Route | Screen |
| --- | --- |
| `/` | Start |
| `/season/:id` | Board |
| `/season/:id/race` | Race |
| `/season/:id/jobs` | Job sheet (P1) |
| `/f/:token` | Farmer view |
| `/results` | Results for 30 seasons (P1) |

**shadcn controls:** `button`, `dialog`, `sheet`, `select`, `input`, `label`, `tabs`, `slider`, `tooltip`, `badge`, `skeleton`.

**State rules**

- TanStack Query holds all data from the API.
- `clock.ts` (Zustand) holds `day`, `playing`, and `speed` only. The two race maps read the same clock.
- The language is in `localStorage`. If storage is not available, use English.

**`lotState.ts`: one function gives the picture of each lot**

| Order | Condition at day `d` | State |
| --- | --- | --- |
| 1 | `d < readyDay` | `GROWING` |
| 2 | `liftDay` exists and `d ≥ liftDay + 1` | `CLEAR` |
| 3 | `d > sowByDay` | `MISSED` |
| 4 | `baleDay` exists and `d ≥ baleDay + 1` | `BALED` |
| 5 | `sowByDay - d ≤ 2` | `URGENT` |
| 6 | All other conditions | `READY` |

A manual plan can pack a lot that no truck lifts. For this lot, save the baler and the bale day, but no lift day. Thus, the map can show bales that stay in the field.

**Recorded season**

1. At Gate 3, save the API responses for seed 10 in `web/public/recorded/`.
2. If `POST /seasons` fails or gives no answer in 8 seconds, load the recorded season.
3. Show this message: "The server is not available. This is a recorded season."
4. In this mode, disable **Add a lot** and permit only the recorded repair.

**Limits:** first JavaScript load ≤ 250 kB gzip. Load `Race`, `Results`, and the Lottie player only when necessary.

---
# Part D: UI/UX

## 14. Visual system

**Idea:** The wall calendar. Many homes in India have a calendar with one page for each date. In this app, the farmer receives one page. All other parts of the screen are quiet.

**Do not use:** gradients on text, glass effects, purple, floating blobs, emoji as icons, or a row of three equal cards on the start page.

### Colours

| Token | Hex | Use |
| --- | --- | --- |
| `--night` | `#14452F` | Headings, top bar, calendar head |
| `--leaf` | `#2E7D4F` | Primary button, clear field |
| `--straw` | `#F2B01E` | Ready straw, selected item |
| `--ember` | `#C23B20` | Missed field, stopped baler, errors |
| `--soil` | `#8A5A34` | Clear field lines |
| `--mist` | `#EAF3EC` | Map ground, quiet panels |
| `--ink` | `#1B2A1F` | Text |
| `--ink-2` | `#4A5A4F` | Quiet text |
| `--paper` | `#FFFFFF` | Page and calendar page |

These text pairs have a contrast of 4.5:1 or more: white on `--night`, `--leaf`, `--ember`, and `--soil`; `--ink` on `--straw` and `--mist`; `--ink-2` on white and `--mist`. For small text on `--mist`, do not use `--leaf`. Use `--night`.

### Type

| Use | Font | Size and weight |
| --- | --- | --- |
| Calendar day number | Mukta | 160 px, 800 |
| Result number | Mukta | 56 px, 800 |
| Page heading | Mukta | 32 px, 800 |
| Panel heading | Mukta | 20 px, 600 |
| Body | Mukta | 16 px, 400, line height 1.5 |
| Label | Mukta | 14 px, 600 |
| Punjabi text | Mukta Mahee | Same sizes |
| Job sheet | System monospace font | 14 px |

Mukta has Latin and Devanagari letters. Mukta Mahee has Gurmukhi letters. Set `font-variant-numeric: tabular-nums` for all numbers that change.

### Space and shape

- Use steps of 8 px. Panel padding is 24 px on a computer and 16 px on a phone.
- Corner radius: 12 px for panels, 8 px for controls, 20 px for the calendar page.
- Use one shadow only, on the calendar page: `0 12px 32px rgb(20 69 47 / .18)`.
- Each control has a height of 44 px or more.
- Focus ring: 3 px, `--straw`, with a 2 px gap.

### Lot pictures

Each state has a colour **and** a pattern. A person who cannot see colours can also read the map.

| State | Fill | Pattern | Mark |
| --- | --- | --- | --- |
| `GROWING` | `#A9CDB4` | None | None |
| `READY` | `#E3C77A` | Short vertical lines | None |
| `URGENT` | `--straw` | Short vertical lines | 3 px `--ember` outline and a clock |
| `BALED` | `#E3C77A` | Three bale blocks | None |
| `CLEAR` | `--soil` | Horizontal soil lines | White check mark |
| `MISSED` | `#6E6A64` | Diagonal lines | White cross |

## 15. Screens

Design first for 1440 × 900 (the shared screen) and for 390 × 844 (the farmer phone). At 768 px and less, the board puts the panel below the map.

### Start (`/`)

- Left: the name, one sentence, a machine level select, and one button.
- Right: a large calendar page. Its date changes to a new date each 3 seconds.
- Bottom: the "Mock data" label and a link to the results page (P1).
- No other sections. The product is one selection away.

### Board (`/season/:id`)

```text
+----------------------------------------------------------------------+
| Pakki Tareekh   Few machines   Mock data              [Make the plan] |
+----------------------------------------------+-----------------------+
|                                              | Straw not collected   |
|                                              |  2 t                  |
|              FIELD MAP (SVG)                 | Total travel 6,700 km |
|       villages, lots, balers, trucks         |-----------------------|
|                                              | [Phone][Urgent][Ours] |
|                                              |-----------------------|
|                                              | Lots (44)   [Add lot] |
|                                              | L07 Sonkhera  25 Oct  |
|                                              | L12 Neelwal   Early no|
+----------------------------------------------+-----------------------+
| [Play]  20 21 22 23 24 25 26 27 28 29 30 31 1 2 3 4   day strip       |
+----------------------------------------------------------------------+
```

The numbers in this picture are examples.

| State | Primary button | Panel |
| --- | --- | --- |
| `DRAFT` | Make the plan | Lot list with **Add a lot** and **Remove** |
| Job runs | Disabled | `SolveOverlay`: step name and the best tonnes until now |
| `PLANNED` | Give the dates | Results, plan switch, **Race the plans** |
| `ISSUED` | No button in the top bar | Dates, QR code, "Select a baler to stop it" |
| Repair complete | See the changes | `RepairResult`: dates that hold, dates that moved |

**Map behaviour**

- The map is an SVG of 900 × 900 units. Scale: 20 units for each kilometre.
- A lot is a rounded square. Side = `22 + tonnes × 0.5` units.
- Move lots that overlap: 60 steps of a simple push. Calculate this one time for each season.
- Draw six village names, three buyer buildings, one canal, and roads from each village to the nearest buyer.
- Select a lot to see its data in the panel. The arrow keys move between lots, and Enter selects a lot.
- A lot list with the same data is always in the panel. Thus, a screen reader does not need the map.

### Race (`/season/:id/race`)

- Two maps are side by side: **Phone-order plan** and **Our plan**.
- One **Play** button starts both maps. The 16 days take 12 seconds.
- Above each map, two numbers increase: straw not collected and total travel.
- A lot adds its tonnes to "not collected" on the day after its sow-by day.
- At the end, the two results move to the centre as two bars for each measure.
- A tab changes the left map to the urgent-first plan. This tab shows that the comparison is fair.
- If the two plans have the same tonnes, show "Same straw collected. Our plan travels {n} km less."
- If our plan travels more, show the true number. Do not hide it.

### Farmer view (`/f/:token`)

- One calendar page fills the screen: month, day number, and weekday.
- Below it: one sentence, then two steps, "Baler comes" and "Truck comes", with their dates.
- Language tabs are at the top: **हिंदी**, **ਪੰਜਾਬੀ**, **English**. The default is Hindi.
- For an early no, the page has no day number. It shows the sentence, the cause, and the other method.
- If the date moves, the old page tears off and the new page appears below it.
- The page reads the API again each 3 seconds.

### Job sheet (P1): ASCII

```text
PAKKI TAREEKH            JOB SHEET            MOCK DATA
DATE 25 OCT 2026                            BALER B2
--------------------------------------------------------
NO  LOT  VILLAGE       TONNES   DO           BUYER
 1  L07  SONKHERA          24   PACK         -
 2  L12  NEELWAL           19   PACK         -
--------------------------------------------------------
LOAD  [##################--]  43 / 45 T

DAY   20 21 22 23 24 25 26 27 28 29 30 31  1  2  3  4
B1     .  #  #  #  #  #  #  #  #  .  .  .  .  .  .  .
B2     .  .  #  #  #  #  X  X  X  X  #  #  .  .  .  .
--------------------------------------------------------
#  WORK     .  NO WORK     X  STOPPED
```

- Each line has 56 characters or less.
- Use ASCII characters only.
- Add three actions: **Copy**, **Print**, and **Download .txt**.

### Results (P1)

- Show a table with three machine levels and three plans: tonnes and kilometres, average of 30 seasons.
- Show one bar chart for tonnes. Draw it in SVG.
- Show the date of the run, the seeds, and the limits of the mock data.

### Conditions that each screen must have

| Condition | Screen |
| --- | --- |
| Data loads | Skeleton with the shape of the page. No spinner |
| No lots | "No lots yet. Add a lot to start." and one button |
| Error | What occurred, and one action: **Try again** |
| Wrong ID | "This season does not exist." and **Open a mock season** |
| Phone width | No horizontal scroll at 360 px |

## 16. Motion and icons

Use `motion/react`. Put `<MotionConfig reducedMotion="user">` around the app.

| Name | Start | Movement | Time |
| --- | --- | --- | --- |
| **Page tear** (primary) | A date is given or moved | The page turns 14° at its top edge, falls 480 px, and fades. The new page is below it | 700 ms, `[0.32, 0, 0.2, 1]` |
| **Season play** (primary) | Play | The day increases at a constant rate. Lots change state. Trucks move on their road | 12 s, linear |
| **Date hold** (primary) | A repair ends | Each date that holds gets a round stamp: scale 1.6 to 1, rotation -8° | 180 ms each, 25 ms apart |
| Number change | A result changes | The number counts to the new value | 600 ms, ease out |
| Panel change | A new panel | 12 px up and fade | 200 ms |
| Button press | Press | Scale 0.98 | 80 ms |
| Baler stops | Stop this baler | The baler shakes 3 times. The Lottie file plays above it | 900 ms |

**If the user prefers less motion:** no page tear, no stamp movement, and no truck movement. Change the day in steps of one day. Show the last state immediately.

Do not animate the page scroll, the page load, or a pointer that moves over a control.

### Animated icons

Use the `generative-icons` CLI. Run it in the `web` folder.

```bash
npx generative-icons@0.1.2 search "calendar check"
npx generative-icons@0.1.2 add ICON_NAME
```

If the tool asks for a setup, run `npx generative-icons@0.1.2 init` first. Replace `ICON_NAME` with the first result that has the correct meaning. Use the Outline style and the Light motion. Put the `.lottie` files in `web/public/motion/`.

| Search words | Where | When it plays |
| --- | --- | --- |
| calendar check | Give the dates | One time, after the dates are given |
| truck delivery | Farmer step 2 | One time, at page open |
| warning | Early no | One time, at page open |
| refresh | Repair in operation | Loop |
| search | Solver in operation | Loop |
| check circle | Repair result | One time |

### Two special animations

1. Connect the MCP server:

```bash
claude mcp add --transport http --scope user creator-mcp https://creator.mcp.lottiefiles.com/mcp
```

2. Run `/mcp` in Claude Code and sign in to LottieFiles.
3. Make `baler-stop.lottie`: 200 × 200, 1 second, a baler with grey smoke. Colours: `#F2B01E`, `#1B2A1F`, `#6E6A64`.
4. Make `field-clear.lottie`: 200 × 200, 1 second, straw goes away and soil lines appear. Colours: `#E3C77A`, `#8A5A34`.

**Limits:** The time limit for all Lottie work is 60 minutes. Each file is 60 kB or less. If a file is not ready, `MotionIcon` shows the Lucide icon.

**Local player file:** The player gets its WASM file from a public CDN by default. Copy `dotlottie-player.wasm` from `node_modules/@lottiefiles/dotlottie-web/dist/` to `web/public/`. Then call `setWasmUrl('/dotlottie-player.wasm')`. Do not import the WASM file with `?url`, because the package does not export it.

| Lucide icon | Use |
| --- | --- |
| `Tractor` | Baler |
| `Truck` | Truck |
| `Factory` | Buyer |
| `CalendarCheck` | Clear-by date |
| `CircleSlash` | Early no |
| `Volume2` | Listen |

## 17. Words

### Screen text (English)

| Place | Text |
| --- | --- |
| Start heading | One firm date for every field |
| Start sentence | Tell each farmer when the straw will be gone. Keep that date when a machine breaks. |
| Start button | Open a mock season |
| Solver steps | Collecting the most straw · Making truck trips shorter · Making baler routes shorter |
| Main result | Straw not collected |
| Second result | Total travel |
| Proven result | The solver proved that no plan collects more straw. |
| Result with a time limit | This is the best plan found in the time limit. |
| Race button | Race the plans |
| Dates button | Give the dates |
| Stop button | Stop this baler |
| Repair result | {n} of {m} dates hold |
| QR text | Scan this code to see the farmer page. |
| `NO_BALER` | No baler is free before your sowing date. |
| `NO_TRUCK` | No truck is free before your sowing date. |
| `BUYER_FULL` | The buyers cannot take more straw before your sowing date. |
| `NO_TIME` | There is not enough time before your sowing date. |

Show the "proven" text only for our first plan, and only if `provenBest` is true.

### Farmer text

| Key | Hindi | Punjabi | English |
| --- | --- | --- | --- |
| Date | आपका खेत इस तारीख तक खाली हो जाएगा। | ਤੁਹਾਡਾ ਖੇਤ ਇਸ ਤਾਰੀਖ ਤੱਕ ਖਾਲੀ ਹੋ ਜਾਵੇਗਾ। | Your field will be empty by this date. |
| Step 1 | बेलर आएगा | ਬੇਲਰ ਆਵੇਗਾ | Baler comes |
| Step 2 | ट्रक आएगा | ਟਰੱਕ ਆਵੇਗਾ | Truck comes |
| Held | आपकी तारीख वही है। | ਤੁਹਾਡੀ ਤਾਰੀਖ ਉਹੀ ਹੈ। | Your date did not change. |
| Moved | आपकी तारीख बदल गई है। | ਤੁਹਾਡੀ ਤਾਰੀਖ ਬਦਲ ਗਈ ਹੈ। | Your date changed. |
| Early no | हम इस बार समय पर पराली नहीं उठा सकते। | ਅਸੀਂ ਇਸ ਵਾਰ ਸਮੇਂ ਸਿਰ ਪਰਾਲੀ ਨਹੀਂ ਚੁੱਕ ਸਕਦੇ। | We cannot remove the straw in time this season. |
| Other method | आज ही केंद्र से सुपर सीडर के बारे में पूछें। | ਅੱਜ ਹੀ ਕੇਂਦਰ ਤੋਂ ਸੁਪਰ ਸੀਡਰ ਬਾਰੇ ਪੁੱਛੋ। | Ask your centre about a Super Seeder today. |
| Mock | यह नमूना डेटा है। | ਇਹ ਨਮੂਨਾ ਡਾਟਾ ਹੈ। | This is mock data. |

A person who reads Hindi and a person who reads Punjabi must check this table before Gate 3. If no person can check the Punjabi text, remove the Punjabi tab.

Use `Intl.DateTimeFormat` with `hi-IN`, `pa-IN`, and `en-IN` for dates.

**Listen button (P1):** Use the browser `speechSynthesis` API. Show the button only if the browser has a voice for the selected language.

---
# Part E: Implementation Technical Design (ITD)

## 18. Tasks

### Members

| Member | Work area | Sleep |
| --- | --- | --- |
| A (Ojas) | Java planner, plan checker, solver explanation | 03:30 to 07:30 |
| B | API, database, hosting, benchmark | 07:30 to 11:30 |
| C | Map, board, race, farmer view | 03:30 to 07:30 |
| D | Words, motion, icons, tests, README, presenter | 07:30 to 11:30 |

If the team has 3 members, A does the API work of B, and C does the hosting. If the team has 2 members, A does A and B, and the other member does C and D. In these cases, build no P1 features.

### Task list

Make one GitHub issue for each task. The task is complete only when the "Done when" condition is true on the main branch.

| ID | Owner | Time | Task | Done when |
| --- | --- | --- | --- | --- |
| T01 | All | 00:30–01:00 | Make the private repo. Invite `HyperLearningTech`. Make the issues. Connect Railway and Vercel | The invitation is sent and the two hosts show the repo |
| T02 | A, C | 01:00–01:30 | Write `types.ts` and the same Java records | The web and API builds pass |
| T03 | B | 01:00–02:30 | Write the API project, the Dockerfile, and Flyway V1 | `/actuator/health` gives `UP` on Railway |
| T04 | A | 01:30–02:30 | Write `/api/solver-check` | It gives `OPTIMAL` on Railway |
| T05 | C | 01:30–03:00 | Write the web project by hand. Add colours, fonts, and shadcn controls | The start page opens on Vercel |
| T06 | D | 01:00–03:00 | Write `en.ts`, `hi.ts`, `pa.ts`, and `CalendarTile` with the page tear | The calendar changes its date on the start page |
| T07 | A | 02:30–03:30 | Write the season generator and `DistanceTable` | The same seed gives the same season two times |
| T08 | C | 03:00–03:30 | Write `project.ts` and a `FieldMap` with fixed data | 44 lots are on the map with no overlap |
| **G1** | All | **03:30** | **Gate 1** | Section 21 |
| T09 | B | 03:30–05:00 | Write the season and lot endpoints, validation, and errors | All conditions in the error table have a test |
| T10 | D | 03:30–05:00 | Write `PlanChecker` and its tests | 6 wrong plans fail, one for each limit |
| T11 | B | 05:00–07:30 | Write the two manual planners and the job service | `POST /plans` saves two plans |
| T12 | D | 05:00–07:30 | Get the six icons. Make the two Lottie files. Write `MotionIcon` | Each icon has a Lucide substitute |
| T13 | A | 07:30–10:00 | Write `CpSatPlanner` for the first plan | The checker passes seeds 1 to 30 at three machine levels |
| T14 | C | 07:30–10:30 | Connect the board to the API. Write `lotState`, `DayStrip`, `LotList`, `LotForm`, and `SolveOverlay` | A user can add a lot and make a plan |
| T15 | A | 10:00–11:30 | Write `BalerRouteImprover` and `RefuseCauseFinder` | Baler distance never increases. Each early no has a cause |
| T16 | C | 10:30–11:30 | Write `PlanSwitch` and the result counters | The numbers agree with the API |
| **G2** | All | **11:30** | **Gate 2** | Section 21 |
| T17 | B | 11:30–13:00 | Write the promise and farmer endpoints | A token gives one farmer view |
| T18 | C | 11:30–13:30 | Write the Race screen | The two maps use one clock and stop together |
| T19 | D | 11:30–13:30 | Write the farmer view and `QrCard` | A phone opens the page from the code |
| T20 | A | 11:30–14:00 | Write the repair model and `RepairService` | The checker passes 30 repairs |
| **G3** | All | **14:00** | **Gate 3: record the season** | Section 21 |
| T21 | B | 14:00–15:30 | Write the disruption endpoint and update the promises | Each promise has the correct status |
| T22 | C | 14:00–16:30 | Write `StopBalerSheet`, the stopped baler, and `RepairResult` | The board shows the dates that hold |
| T23 | D | 14:00–16:30 | Add the stamp movement, the page tear for a new date, and less motion | The movement agrees with Section 16 |
| T24 | A, B | 15:30–17:00 | Add recorded mode, limits for requests, and security headers | The app opens when the API is off |
| **G4** | All | **17:00** | **Gate 4: P0 is complete** | Section 21 |
| T25 | A, B | 17:00–19:00 | P1: F9, then F10, then F11 | Each feature has a link in the app |
| T26 | C | 17:00–19:00 | Correct the UI. Do the UI checks in Section 20 | All UI checks pass |
| T27 | D | 17:00–20:00 | Write the README. Record the video. Do F12 only if there is time | A new person can start the project from the README |
| **G5** | All | **20:30** | **Gate 5: stop all code** | Section 21 |

From 20:30 to 21:15, practise the demo two times. From 21:15 to 21:30, send the submission.

## 19. GitHub

- Repo name: `pakki-tareekh`. Folders: `web`, `api`, `docs`.
- Branch name: `t13-cp-sat-planner`. Use one branch for each task.
- Merge each task with a short pull request: what changed, how you tested it, and known problems. One other member reads it.
- If all other members sleep, merge it. Then ask for the review after they wake.
- Keep the author of each commit correct. Each member uses the GitHub account of that member.
- Make a commit when a step works, usually after 30 to 60 minutes of work.
- Commit message: `type(area): what changed`. Types: `feat`, `fix`, `test`, `docs`, `refactor`, `chore`.

| Good message | Bad message |
| --- | --- |
| `feat(planner): add truck hour limit for each day` | `update` |
| `test(checker): reject a lift before the bale day` | `final code` |

- Milestones: `G1 Live base`, `G2 Our plan`, `G3 Full journey`, `G4 Repair`, `G5 Release`.
- At each gate, add one screenshot and three lines to `docs/progress.md`.
- Put no keys in the repo. Put `.env` in `.gitignore`. Add `.env.example`.

## 20. Tests

### API tests (JUnit)

| Test | Pass condition |
| --- | --- |
| Generator | The same seed gives equal data. All values are in their limits |
| Manual planners | A season with 3 lots gives the result that you calculate by hand |
| CP-SAT planner | For seeds 1 to 30, our plan never leaves more tonnes than the two manual plans |
| Stopped baler | No assignment uses a stopped baler and day |
| Kept lots | A repair does not change a lot with a lift before the stop day |
| Dates | `HELD` occurs only if the new lift day ≤ the clear-by day |
| Checker | It rejects one wrong plan for each limit |
| API | Each error in Section 11 gives its status and code |

### Web tests

- Vitest: `lotState` (all six states), `project`, and `format`.
- Playwright: one test for the full journey, from the start page to a repair. Run it on the live URL at each gate from Gate 3.

### UI checks

1. Do the full journey with the keyboard only.
2. Set the browser to "reduce motion". Do the full journey again.
3. Zoom to 200%. No text is cut.
4. Use a grey filter. All six lot states are different.
5. Run Lighthouse on the start page, the board, and the farmer view. The accessibility result is 95 or more.
6. Open the farmer view on one Android phone and one iPhone.
7. Set the network to "Slow 4G". The farmer view opens in 4 seconds or less.

## 21. Gates and cuts

| Gate | Condition | If the gate fails |
| --- | --- | --- |
| G1, 03:30 | The live web app reads `/api/solver-check` from the live API | Use the Cloudflare Tunnel from the laptop of member B. Keep the laptop on power |
| G2, 11:30 | The live board shows three correct plans | Remove step 3 (baler route). If the solver fails, limit each step to 1 second |
| G3, 14:00 | The live app completes journey steps 1 to 7 | Stop all motion work. All members work on the journey |
| G4, 17:00 | The live app repairs a plan, and the dates that hold are correct | Do not start P1. Work on F8 until 19:00 |
| G5, 20:30 | All P0 tests pass on the live URL | Go back to the last good commit. Do not send a risky change |

**Cut order.** Remove the first item first: F12, F11, F10, F9, the two special animations, the Punjabi tab, the urgent-first tab in the race.

**Do not remove:** the live URL, the two manual plans, the race, the clear-by date, and the repair.

### Main risks

| Risk | Action |
| --- | --- |
| Railway does not accept the account | Use the Cloudflare Tunnel. Decide before 01:00 |
| The API uses more than 1 GB of memory | Set `SOLVER_WORKERS=1` and `-Xmx256m` |
| Repair takes more than 10 seconds | The result is still correct. Show the best number until now |
| Seed 10 gives a small difference | Show the true result. Then show the 30 seasons |
| A judge tests a very large season | The API refuses more than 60 lots |
| The team is tired | Obey the sleep times. A tired presenter costs more points than a missing P1 feature |

## 22. Demo

The time is 6 minutes. Member D speaks. Member C controls the app. Member A answers the solver questions. Member B answers the API questions.

| Time | Action | Words |
| --- | --- | --- |
| 0:00 | Show the start page | "A farmer who burns the straw knows that the field is empty tonight. A farmer who waits for a machine does not know. We give the farmer a date." |
| 0:35 | Open the season with few machines | "This is a mock block: 44 lots, 3 balers, 5 trucks, and 3 buyers. A field is empty only after a truck takes the straw." |
| 1:05 | Make the plan | "The solver makes our plan. A different part of the code checks it." |
| 1:30 | Race the plans | "Left: the first call gets the first machine. Right: our plan. Same machines." |
| 2:15 | Show the urgent-first tab | "This is a better manual method. We also compare with it, because that is fair." |
| 2:40 | Give the dates. Ask a judge to scan the code | "You are now the farmer. This is your date." |
| 3:20 | Ask a judge to select a baler. Stop it for 4 days | "One baler stopped. The system protects the dates first, then the straw, then the distance." |
| 4:10 | Show the stamps and the farmer page | Read the true number: "{n} of {m} dates hold." |
| 4:40 | Show the 30 seasons or the plan switch | "One season can be lucky. This is the average of 30." |
| 5:10 | Show the architecture diagram and GitHub | "One API, one job queue, one solver, one independent checker." |
| 5:40 | Say the limits | "The data is mock. The next step is one real block for one season." |

**Before the demo**

1. Open the live URL 15 minutes before the call.
2. Make one season and one plan. Keep it open in a second tab.
3. Select the lot for the QR code. Use a lot with a ready day after the stop day.
4. Turn off all notifications.
5. Keep the video ready in a third tab.

**Questions**

| Question | Answer |
| --- | --- |
| Is this new? | "Schedulers for farm machines exist. We did not find one that gives a date for an empty field and protects that date in a repair." |
| Why CP-SAT? | "The problem has yes or no decisions with strict limits. CP-SAT also tells us if a result is proven best." |
| Is the comparison fair? | "All plans use the same machines and limits. We also compare with a good manual method." |
| What if the tonnes are wrong? | "The coordinator changes the season before the dates. After the dates, we have a one-day safety margin. A correction of tonnes after the dates is not built yet." |
| Does this stop burning? | "We do not claim that. We show that more straw is collected, or that trucks travel less, in mock data." |
| Did you use AI? | "Yes. The README lists where. Each of us can explain our part." |

## 23. Submission

Do these steps from 21:15 to 21:30:

1. Send the final repo URL.
2. Send the live URL in its form.
3. Open the live URL on a phone with mobile data.
4. Make sure that `HyperLearningTech` has access to the repo.
5. Make sure that no key is in the repo history.
6. Make no commit after 22:00.

### README contents

1. Problem ID, title, and track.
2. One-sentence description, live URL, and one screenshot.
3. Problem, solution, and users.
4. Features, with the P0 and P1 status.
5. Results table, with the date, the seeds, and the words "mock data".
6. Architecture diagram and the planner goals.
7. Setup: Java 21, Node 22, PostgreSQL, and the environment variables.
8. Tests: how to run them.
9. Work of each member.
10. AI and external code: Claude, shadcn components, generative-icons, and the Lottie files. Write which files AI helped to make.
11. Known limits.

### Known limits to write

- All data is mock.
- Distance is a calculation. It is not a road route.
- The plan uses full days, and not hours, for balers.
- The system must know how long a baler will be stopped.
- The system does not send a real SMS.

## 24. Sources

| Subject | Source | Read on |
| --- | --- | --- |
| Rules | [Rulebook](https://hackathon.hyperlearningtech.in/documents/winter-hackathon-26-official-rulebook.pdf), [rules page](https://hackathon.hyperlearningtech.in/rules) | 26 and 25 December 2026 copies |
| Points | [Judging rubric](https://hackathon.hyperlearningtech.in/documents/Judging-Rubric.pdf) | 27 December 2026 |
| Awards | [Event page](https://hackathon.hyperlearningtech.in/) | 26 December 2026 copy |
| API host | [Railway trial](https://docs.railway.com/pricing/free-trial) | 26 December 2026 copy |
| Other hosts | [Render free](https://render.com/docs/free), [Render prices](https://render.com/pricing), [Hugging Face Spaces](https://huggingface.co/docs/hub/spaces-overview) | 25 and 26 December 2026 copies |
| Lottie MCP | [LottieFiles, Claude Code](https://lottiefiles.com/mcp/claude-code) | 27 December 2026 |
| Icons | [Generative Icons](https://generativeicons.com/) | 27 December 2026 |
| Controls | [shadcn with Vite](https://ui.shadcn.com/docs/installation/vite) | 26 December 2026 copy |
| Spring Boot | [Version 4.1.3](https://spring.io/blog/2026/11/20/spring-boot-4-1-3-available-now/) | 27 December 2026 |
| OR-Tools | [Maven Central](https://central.sonatype.com/artifact/com.google.ortools/ortools-java) | 27 December 2026 |

ASD-STE100 has a controlled dictionary. This plan uses its writing rules. No person checked the plan against the full dictionary.
