# Pakki Tareekh

**One firm date for every field.** Other tools book a machine. We give a date, and we keep it when a machine breaks.

- **Live app:** https://pakki-tareekh-production.up.railway.app (no login)
- **Problem:** HLT-WM-10, Crop Residue Collection Scheduling
- **Track:** Waste Management
- **Built by:** Ojas Sharma, solo

> All data in this app is **mock data**. The villages, farmers, machines and buyers are invented.

![The front page: a block of fields in 3D, each with its date](docs/images/front.png)

## The problem

After the rice harvest, a farmer has only a few days to clear the straw and sow the next crop. A farmer who burns the straw knows the field is empty tonight. A farmer who waits for a machine does not.

A field is empty only when a baler has packed the straw **and** a truck has taken it away. Booking a baler alone does not answer the farmer's question: "When can I sow?"

## The solution

Pakki Tareekh ("firm date" in Hindi) plans the balers, trucks and buyers together. Then it plays the finished plan through 2,000 made-up bad seasons with breakdowns, rain, late harvests and missing trucks. Each farmer gets one of three answers:

| Answer | Rule | What the farmer sees |
| --- | --- | --- |
| **Pakki** (firm) | The field is empty by this day in at least 90 of 100 test seasons | The earliest such day |
| **Kacchi** (provisional) | It is in the plan, but no day before sowing reaches 90 | The sow-by day, marked as provisional, with the number |
| **Early no** | It is not in the plan | A no today, with the reason, while there is still time to choose something else |

If a baler breaks, the plan is repaired. Keeping the dates already given comes first, before straw and distance.

**Who uses it**

| User | What they get |
| --- | --- |
| Coordinator of a collection centre | A board with the map, the plans, and one button for each step |
| Farmer | A phone page with one date, in Hindi or English |
| Baler and truck drivers | A phone page with today's jobs, one large button per job, and **My machine broke** |

Farmers and drivers need no app and no login. Each has a private link and a QR code.

<img src="docs/images/farmer.png" alt="The farmer's page in Hindi, with a stamp that says the date holds" width="260"> <img src="docs/images/driver.png" alt="The driver's page in Hindi, with a finished job and the form for a breakdown" width="260">

## Try it

1. Open the live app. Every field asks "when?" until its date is ready. The first plan takes about 10 seconds.
2. Switch between **Today** and **With firm dates** to see the same season planned both ways.
3. Click a field to see its date and how it did in the test seasons.
4. Stop a baler. The plan is repaired, and the page says how many dates hold.
5. Click **Open the coordinator's board**. Open a farmer's page and a driver's page from their QR codes.
6. On a baler driver's page, tap **My machine broke**. The board, the farmer's page and the driver's page all change by themselves.

## Features

- A 3D view of the block, with a flat map where 3D is not available
- Three plans for the same season: first call first, urgent first, and ours
- A race between a manual plan and our plan, on one clock
- A pakki date, a kacchi date or an early no for every farmer
- Drivers tap Baled and Lifted. A repair never changes what they tapped
- Repair after a breakdown, with every date marked as held, moved or lost
- Charts of the test seasons and of the solver's search
- Works at 360 px wide, with the keyboard only, and with reduced motion

![The board after a baler stopped](docs/images/board.png)

## Results (mock data)

**30 random seasons, average** (44 lots, 3 balers, 5 trucks, seeds 1 to 30)

| Plan | Straw left | Total travel | Pakki dates | Days that bales wait, all lots | Dates that hold after a 4-day breakdown |
| --- | --- | --- | --- | --- | --- |
| First call first | 61 t | 8,372 km | 35.0 of 42.1 | 5 | 41.6 of 42.1 |
| Urgent first | 2 t | 8,917 km | **38.2** of 43.9 | 8 | 43.7 of 43.9 |
| Solver, only straw and distance | 0 t | **7,840 km** | 33.1 of 44 | 58 | 43.6 of 44 |
| **Ours** | **0 t** | 8,383 km | 37.2 of 44 | 13 | 43.6 of 44 |

What this shows:

- Ours is almost as firm as a careful dispatcher who always takes the most urgent field, with 6% less travel.
- It never left more straw than urgent first.
- The goal for firm dates works: 4 more pakki dates than the same solver without it, and bales wait 13 days instead of 58. It costs 7% more travel.
- It does **not** show that our solver keeps more dates after a breakdown. All four plans were repaired by the same solver, and three of them do equally well. We did not measure a repair by hand.

**The season you see in the app** (44 lots, 1,465 tonnes of straw, 16 days, seed 10)

| Machines | First call first | Urgent first | Ours | Pakki dates, ours | Dates that hold after baler B1 stops from day 5 for 4 days |
| --- | --- | --- | --- | --- | --- |
| Just enough: 3 balers, 5 trucks | 139 t left, 8,165 km | 0 t left, 8,839 km | **0 t left, 7,195 km** | 39 of 44 | 44 of 44 |
| Few: 2 balers, 4 trucks | 437 t left, 4,559 km | 350 t left, 4,891 km | **309 t left**, 5,049 km | 25 of 33 | 29 of 33 |
| Enough: 4 balers, 7 trucks | 0 t left, 8,652 km | 0 t left, 9,750 km | **0 t left, 7,142 km** | 43 of 44 | 44 of 44 |

A date that holds can still turn from pakki to kacchi, because a repair uses up spare days. With just enough machines, 32 dates were pakki after the breakdown.

The solver has a time limit, so our numbers change slightly between runs. With few machines, our plan is the best one found in that time. It is not proved to be the best possible.

## How it works

```mermaid
flowchart LR
  board[Coordinator's board] --> api
  phone[Farmer's phone] --> api
  driver[Driver's phone] --> api
  subgraph app [One Docker image]
    api[Spring Boot API] --> planners[Manual planners and solver]
    planners --> checker[Plan checker]
    checker -->|only good plans| test[Stress test: 2,000 bad seasons]
    test --> store[Seasons with a version]
    api --> store
  end
  store -.->|optional| postgres[(Postgres)]
  api -.->|optional| inngest[Inngest: repair in saved steps]
```

- **One app:** Spring Boot serves the API and the built React site from one address.
- **Solver:** OR-Tools CP-SAT solves one goal, locks the result, then solves the next.
  - First plan: least straw left, then least truck distance, then the most spare days before sowing. For the last goal, the trucks may drive up to 8% further.
  - Repair: fewest broken dates first, then the same three goals.
  - Both end with a short search for shorter baler routes.
- **Plan checker:** separate code recalculates every limit and result. A plan that fails is never shown.
- **Stress test:** plain Java, without the solver. Every baler has a 35% chance to break for 1 to 3 days, there is a 40% chance of one wet day, each lot has a 15% chance to be ready 1 to 2 days late, and each day has a 10% chance that one truck is missing. These rates are our assumptions, not measurements.
- **Repair:** finished work never changes. A date holds if the new truck day is still on or before it.
- **Repair workflow:** four steps: solve, check, stress-test, publish. With Inngest, each step is saved, so a repair goes on after a restart, and two breakdowns within 3 seconds become one repair. Without Inngest, the same steps run inside the request.
- **Versions:** every change gives a season the next version number. An answer based on an old version is never saved.
- **If a repair fails:** the old plan and dates stay.

| Folder | Contents |
| --- | --- |
| `api/` | Java 21, Spring Boot, OR-Tools, JUnit, optional Postgres and Inngest |
| `web/` | React, TypeScript, Vite, Tailwind, TanStack Query, Motion, Three.js, Vitest |
| `docs/` | [The plan](docs/plan.md), [the exact rules](docs/spec.md) |

## Run it

**With Docker** (nothing else to install):

```sh
docker build -t pakki .
docker run --rm -p 8080:8080 pakki
```

Open http://localhost:8080. To check the solver, open http://localhost:8080/api/health. It should say `OPTIMAL`.

**For development**, you need Java 21 or newer, Maven, Node 24 and pnpm 12. Use two terminals:

```sh
mvn -f api/pom.xml spring-boot:run
```

```sh
pnpm -C web install
pnpm -C web dev
```

Open http://localhost:5173.

**Settings** are optional environment variables:

| Name | Default | Use |
| --- | --- | --- |
| `PORT` | `8080` | Port of the app |
| `SOLVER_SECONDS` | `8` | Time limit for one solve. Use more on a slow server |
| `DATABASE_URL` | none | Postgres address. Without it, seasons live in memory |
| `INNGEST_EVENT_KEY`, `INNGEST_SIGNING_KEY` | none | Keys for Inngest Cloud. Without them, repairs run inside the app |
| `INNGEST_DEV` | none | `1` for a local Inngest dev server. Never on a public site |
| `JAVA_TOOL_OPTIONS` | `-Xmx384m` in Docker | Memory limit for Java |

To try the QR code on your own computer, open the app at an address your phone can reach, not `localhost`.

## Tests

```sh
mvn -f api/pom.xml test
pnpm -C web test
```

There are 170 API tests and 59 web tests. The important ones:

- The checker rejects a broken plan for each limit.
- A 3-lot season matches a calculation done by hand.
- For seeds 1 to 10 at both levels, our plan passes the checker and never leaves more straw than the manual plans.
- For the same seeds, a repair passes the checker and never changes finished work.
- A job that a driver tapped survives a repair, and Lifted needs Baled first.
- A breakdown from a driver's page asks the solver exactly the same question as one from the board.
- A repair that is based on an old version of the season is never published.

The two database tests need a real Postgres, so they only run when `TEST_DATABASE_URL` is set. The results for 30 seasons come from this command, which takes about 25 minutes:

```sh
mvn -f api/pom.xml test -Dtest=EvidenceTest -Devidence=1-30
```

## Known limits

- All data is mock. Distances are estimates, not road routes.
- Balers are planned in whole days, not hours.
- The coordinator must enter how long a baler will be stopped.
- With enough machines, the urgent-first method collects as much straw as our plan, and its dates are slightly firmer. Ours then only saves travel.
- Without a database, a restart clears all seasons, and their QR codes stop working.
- The rates in the stress test are assumptions. "90 of 100" is about our test seasons, not about real ones.
- Links are the only protection. Anyone who has a driver's link can tap for that driver.
- We do not claim that this stops burning or saves a specific amount of carbon.

## Next steps

- One real block for one season, to replace the assumed rates with measured ones.
- One durable workflow per promise, which notices by itself when a job is late. This needs a rule for jobs that nobody taps, because they count as done today.

## Use of AI

Claude Code, an AI coding tool by Anthropic, wrote most of the code, tests and documents, and made most of the later commits. It worked in small steps from the plan in `docs/plan.md` and from a written brief for the redesign. The look of the front page started from an HTML prototype that came with the brief. None of the prototype's numbers are used: every result here comes from the code in this repo.

Ojas made the product decisions, checked the Hindi text, and tested the farmer page on a real phone.

The app itself does not use AI. The plans come from a solver and fixed rules.
