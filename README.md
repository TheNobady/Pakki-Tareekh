# Pakki Tareekh

**One firm date for every field.** Other tools book a machine. We give a date, and we keep it when a machine breaks.

- **Live app:** https://pakki-tareekh-production.up.railway.app (no login)
- **Problem:** HLT-WM-10, Crop Residue Collection Scheduling
- **Track:** Waste Management
- **Built by:** Ojas Sharma, solo

> All data in this app is **mock data**. The villages, farmers, machines and buyers are invented.

![The board after a baler stopped: 29 of 33 dates hold](docs/images/board.png)

## The problem

After the rice harvest, a farmer has only a few days to clear the straw and sow the next crop. A farmer who burns the straw knows the field is empty tonight. A farmer who waits for a machine does not.

A field is empty only when a baler has packed the straw **and** a truck has taken it away. Booking a baler alone does not answer the farmer's question: "When can I sow?"

## The solution

Pakki Tareekh ("firm date" in Hindi) plans the balers, trucks and buyers together. Each farmer gets one date by which the field will be empty.

- If the straw can't be collected in time, the farmer gets an **early no** with the reason, while there is still time to choose something else.
- If a baler breaks, the plan is repaired. Keeping the dates already given comes first, before straw and distance.

**Who uses it**

| User | What they get |
| --- | --- |
| Coordinator of a collection centre | A board with the map, the plans, and one button for each step |
| Farmer | A phone page with one date, in Hindi or English. No app and no login |

<img src="docs/images/farmer.png" alt="The farmer's page in Hindi, with a stamp that says the date holds" width="260">

## Try it

1. Open the live app and click **Open a mock season**.
2. Click **Make the plan**. This takes up to about 10 seconds.
3. Click **Race the plans** to play a manual plan and ours side by side.
4. Back on the board, click **Give the dates**.
5. Scan the QR code with a phone to open that farmer's page.
6. Choose a baler on the map and click **Stop this baler**. The board shows how many dates hold, and the farmer's page updates by itself.

## Features

- Three plans for the same season: first call first, urgent first, and ours
- A map and a lot list that show each lot's state on any day
- A race between a manual plan and our plan, on one clock
- A date or an early no for every farmer, each with a private link and QR code
- Repair after a baler stops, with every date marked as held, moved or lost
- Works at 360 px wide, with the keyboard only, and with reduced motion

## Results (mock data)

One mock season: 44 lots, 1,465 tonnes of straw, 16 days, seed 10. All plans use the same machines and limits.

**Few machines (2 balers, 4 trucks)**

| Plan | Straw not collected | Total travel |
| --- | --- | --- |
| First call first | 437 t | 4,559 km |
| Urgent first | 350 t | 4,891 km |
| **Ours** | **308 t** | 4,830 km |

**Enough machines (4 balers, 7 trucks)**

| Plan | Straw not collected | Total travel |
| --- | --- | --- |
| First call first | 0 t | 8,652 km |
| Urgent first | 0 t | 9,750 km |
| **Ours** | 0 t | **6,417 km** |

**After baler B1 stops from day 5 for 4 days**

| Machines | Dates that hold | Straw not collected |
| --- | --- | --- |
| Few | 29 of 33 | 308 t before, 437 t after |
| Enough | 44 of 44 | 0 t before and after |

The solver has a time limit, so our numbers change slightly between runs. With few machines, our plan is the best one found in that time. It is not proved to be the best possible.

## How it works

```mermaid
flowchart LR
  board[Coordinator's board] --> api
  phone[Farmer's phone] --> api
  subgraph app [One Docker image]
    api[Spring Boot API] --> planners[Manual planners and solver]
    planners --> checker[Plan checker]
    checker -->|only good plans| store[Seasons in memory]
    api --> store
  end
```

- **One app:** Spring Boot serves the API and the built React site from one address.
- **Solver:** OR-Tools CP-SAT solves one goal, locks the result, then solves the next.
  - First plan: least straw left, then least truck distance.
  - Repair: fewest broken dates, then least straw left, then least truck distance.
  - Both end with a short search for shorter baler routes.
- **Plan checker:** separate code recalculates every limit and result. A plan that fails is never shown.
- **The date:** the day the truck comes plus one spare day, but never after the farmer's sow-by day.
- **Repair:** finished work never changes. A date holds if the new truck day is still on or before it.
- **If a repair fails:** the old plan and dates stay.

| Folder | Contents |
| --- | --- |
| `api/` | Java 21, Spring Boot, OR-Tools, JUnit |
| `web/` | React, TypeScript, Vite, Tailwind, TanStack Query, Motion, Vitest |
| `docs/` | [The plan](docs/plan.md) and [the exact rules](docs/spec.md) |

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
| `JAVA_TOOL_OPTIONS` | `-Xmx384m` in Docker | Memory limit for Java |

To try the QR code on your own computer, open the app at an address your phone can reach, not `localhost`.

## Tests

```sh
mvn -f api/pom.xml test
pnpm -C web test
```

There are 113 API tests and 45 web tests. The important ones:

- The checker rejects a broken plan for each limit.
- A 3-lot season matches a calculation done by hand.
- For seeds 1 to 10 at both levels, our plan passes the checker and never leaves more straw than the manual plans.
- For the same seeds, a repair passes the checker and never changes finished work.

## Known limits

- All data is mock. Distances are estimates, not road routes.
- Balers are planned in whole days, not hours.
- The coordinator must enter how long a baler will be stopped.
- With enough machines, the urgent-first method can collect as much straw as our plan. Ours then only saves travel.
- Seasons live in memory. A restart clears them, and their QR codes stop working.
- We do not claim that this stops burning or saves a specific amount of carbon.

## Use of AI

Claude Code, an AI coding tool by Anthropic, wrote most of the code, tests and documents, working in small steps from the plan in `docs/plan.md`. Ojas made the product decisions, committed each step, checked the Hindi text, and tested the farmer page on a real phone.

The app itself does not use AI. The plans come from a solver and fixed rules.
