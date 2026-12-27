# Pakki Tareekh: spec

Read the section you need for the current step in [plan.md](plan.md). If the two files disagree, the plan wins.

## 1. Words used in code and on screen

| Word | Meaning |
| --- | --- |
| Lot | The straw of one group of fields in one village |
| Ready day | First day a baler can work on the lot |
| Sow-by day | Last day a truck can remove the straw |
| Clear-by day | The date the farmer gets. It comes from the stress test in section 6b |
| Pakki | A firm date: it held in at least 90 of 100 test seasons |
| Kacchi | A provisional date: the lot is planned, but no day up to the sow-by day reaches 90 |
| Early no | Telling the farmer that the lot can't be served |
| PHONE | Manual plan: the first call gets the first machine |
| URGENT | Manual plan: the nearest sow-by day gets the first machine |
| OURS | The solver's plan |
| REPAIR | The new plan after a baler stops |

Days are integers from 0 to 15. Day 0 is 20 October 2026.

## 2. Mock season generator (step 3)

Use `new java.util.Random(seed)`. The default seed is 10. Do not search for a seed that looks better.

| Value | Rule |
| --- | --- |
| Area | 45 km × 45 km. South-west corner at 30.00 N, 75.40 E. Store positions as `x`, `y` in km from that corner |
| Villages | 6 centres, uniform from 5 to 40 km on each axis: Keharpur, Sonkhera, Neelwal, Jandgarh, Motipind, Rattanwas |
| Lots | 44, `L01` to `L44`. Random village, Gaussian offset with a 4 km standard deviation, kept inside the area |
| Tonnes | Uniform integer, 18 to 45 |
| Ready day | `(int) gaussian(4, 2.6)`, limited to 0 to 9 |
| Sow-by day | Ready day + uniform 4 to 8, limited to 15 |
| Call rank | Sort by ready day + uniform(-2, 2) |
| Balers | 45 tonnes a day each. Uniform start position |
| Trucks | 9 tonnes a trip, 10 hours a day, 25 km/h, 1 hour to load and unload each trip |
| Buyers | Pellet plant (70 t/day, 750 t total), Power plant (60, 550), Paper mill (45, 400). Uniform position |

| Level | Balers | Trucks | Screen name |
| --- | --- | --- | --- |
| `FEW` | 2 | 4 | Few machines |
| `TIGHT` (default) | 3 | 5 | Just enough machines |
| `ENOUGH` | 4 | 7 | Enough machines |

## 3. Distances

- Distance = straight line × 1.3.
- Trips = `ceil(tonnes / 9)`.
- Truck km for a lot = 2 × trips × distance to the buyer.
- Truck hours for a lot = truck km / 25 + trips.
- Baler km = from the start point through its lots day by day, nearest lot first within a day. No return trip.
- Total travel = truck km + baler km.
- The two results of a plan are **straw not collected (t)** and **total travel (km)**.

## 4. Limits every plan must meet

| No. | Limit |
| --- | --- |
| L1 | A collected lot has exactly one bale day and one lift day, both from its ready day to its sow-by day |
| L2 | Bale day ≤ lift day |
| L3 | Each baler packs at most 45 t a day |
| L4 | Truck hours each day ≤ trucks × 10 |
| L5 | Each buyer takes at most its daily tonnes |
| L6 | Each buyer takes at most its total tonnes |
| L7 | No baler works on a day when it is stopped |

`PlanChecker` recalculates all of these and both results from the raw data. It must not share code with the planners. If a plan fails, return an error and keep the previous plan.

## 5. Manual planners (step 4)

Both use the same procedure. Only the sort order differs. For each day:

1. List the ready lots that are not baled and not past their sow-by day. PHONE sorts by call rank. URGENT sorts by sow-by day, then larger tonnes.
2. Give each lot the nearest baler with enough capacity left that day. The baler moves to that lot.
3. List the baled lots that are not lifted and not past their sow-by day. PHONE sorts by bale day, then call rank. URGENT sorts by sow-by day.
4. Send each lot to the nearest buyer that has daily and total room, if truck hours allow.

A lot that is baled but never lifted counts as not collected. Keep its bale day so the map can show the bales left in the field.

## 6. Our planner (step 5)

CP-SAT model. Create variables only for days from the ready day to the sow-by day.

- `x[lot, baler, day]`: this baler packs the lot on this day.
- `y[lot, buyer, day]`: trucks take the lot to this buyer on this day.
- `z[lot]`: the lot is collected. Sum of `x` = `z`, and sum of `y` = `z`.
- L2 to L7 are linear constraints. For L4, use integers: hours × 100, rounded up.

Goals, solved one after the other. After each one, add its result as a limit and pass the solution on as a hint.

1. Minimum tonnes not collected. The first hint is the URGENT plan.
2. Minimum truck km.
3. The most spare days. Truck km may grow to 1.08 × the result of goal 2. Then make this sum small, with `C = {100, 45, 20, 8, 3, 1, 0}`:
   - baler on day d: `2 × C[min(6, sowByDay - d)] + d`
   - truck on day d: `C[min(6, sowByDay - d)] + 2 × d`
4. Shorter baler routes, by moving a lot to another baler or an earlier day, or swapping two lots of the same day. Work never moves to a later day. This is a plain search after the solver, limited to half a second. It must keep every limit in section 4.

Settings:

- `num_workers = 2`, `random_seed = 1`.
- `SOLVER_SECONDS` is the total for one solve. The default is 8. Goals 1 and 2 get a quarter each and goal 3 gets half. In a repair, keeping the dates may use half of the time, and the goals after it share what is left. If the solver finds no answer for the dates, the repair fails and the old plan stays.
- Accept `OPTIMAL` or `FEASIBLE`. Set `provenBest` only if goal 1 is `OPTIMAL`.
- If a manual plan leaves less straw than the solver result, use that manual plan and log a warning.
- Call `Loader.loadNativeLibraries()` once, at startup.
- Allow one solve at a time, using a fair `Semaphore(1)`. If a request waits more than 30 seconds, return 503 with `BUSY`.

**Early-no cause.** Use the first one that is true over the lot's allowed days: no baler has room on any day (`NO_BALER`), truck hours are short on every day (`NO_TRUCK`), no buyer has room on any day (`BUYER_FULL`), otherwise `NO_TIME`.

## 6b. Stress test

`StressTest` plays a finished plan through 2,000 bad seasons, always the same ones. It has no solver. The rates are assumptions. They live in `BadDays`, and the API sends them so the screen can show them.

| What goes wrong | Rate |
| --- | --- |
| Each baler breaks once, for 1 to 3 days | 35% |
| One wet day, when nobody works | 40% |
| Each lot is ready 1 or 2 days late | 15% |
| One truck is missing, each day | 10% |

Each season is played day by day. Work goes in its planned order and never starts before its planned day. A job that can't be done waits, and later jobs that fit still go ahead. L3, L4, L5 and L7 count here too. After its sow-by day a lot is lost.

- **Pakki:** the clear-by day is the first day by which at least 90% of the seasons had emptied the field.
- **Kacchi:** if there is no such day, the clear-by day is the sow-by day, shown with its percentage.
- After a repair, the new plan is tested from the stop day on, and the past is taken as fact. A date that holds keeps its day but gets a new percentage, so it can change between pakki and kacchi.

## 7. Repair (step 9)

Input: baler, `fromDay` (1 to 14), `days` (1 to 7). One stop per baler. A later stop repairs the current plan and keeps the earlier stops.

1. Lots with `liftDay < fromDay` are done. Fix them exactly as they were.
2. Lots with `baleDay < fromDay ≤ liftDay` keep their bale slot. Only the lift is planned again.
3. Every other lot is planned again from `fromDay`, including lots that got an early no.
4. The stopped baler has no variables on its stopped days.
5. A job that a driver tapped is a fact, also on the stop day itself. It stays exactly as it is and uses up its part of that day's limits. The checker rejects a plan that says anything else.
6. While a repair runs, taps and the season day can't change.

Goals in order: fewest broken dates, then fewest tonnes not collected, then least truck km, then the most spare days and shorter baler routes as in section 6. A date holds if the new `liftDay` ≤ the promised clear-by day. If the repair fails, keep the old plan and show an error.

| Result for the lot | Status | Farmer's date |
| --- | --- | --- |
| Had a date, and it holds | `HELD` | Unchanged |
| Had a date, now lifted later | `MOVED` | New clear-by day |
| Had a date, now not collected | `REFUSED` | None |
| Had an early no, now collected | `PROMISED` | New clear-by day |

Before any repair, lots are `PROMISED` or `REFUSED`. After one, `oldClearByDay` holds the date from before it. In "{n} of {m} dates hold", m counts the lots with an `oldClearByDay` and n counts the `HELD` ones.

Tests: lots that are already done never change, `HELD` appears only when the date really holds, and the checker passes for seeds 1 to 10 at both levels.

## 8. API

| Method and path | Use | Success |
| --- | --- | --- |
| `GET /api/health` | Solves a tiny model | 200 `{"solver":"OPTIMAL"}` |
| `POST /api/seasons` | Body `{"level":"TIGHT"}` | 201, Season |
| `GET /api/seasons/{id}` | All board data, including plans and dates | 200, Season |
| `POST /api/seasons/{id}/plans` | Make the three plans | 200, Season |
| `POST /api/seasons/{id}/dates` | Give the dates | 200, Season |
| `POST /api/seasons/{id}/stops` | Body `{"balerId","fromDay","days"}`. Stop and repair | 200, Season |
| `POST /api/seasons/{id}/day` | Body `{"day"}`. Move the season on. It can't go back | 200, Season |
| `GET /api/farmer/{token}` | One farmer's date | 200, Farmer |
| `GET /api/driver/{token}` | Jobs of today and tomorrow | 200, Driver |
| `POST /api/driver/{token}/taps` | Body `{"lotId","done"}`. Baled or Lifted; `done: false` undoes it | 200, Driver |
| `POST /api/driver/{token}/breakdown` | Body `{"days"}`. The same stop and repair as on the board, from the season day | 200, Driver |

Season states: `DRAFT` → `PLANNED` → `ISSUED`. A repair keeps the season in `ISSUED`.

Errors use Spring `ProblemDetail` with an extra `code`: `INVALID_INPUT` (400), `NOT_FOUND` (404), `WRONG_STATE` (409), `BUSY` (503), `PLAN_FAILED` (500, a plan did not pass the checker).

- Season IDs are random UUIDs. Farmer and driver tokens are 16 bytes from `SecureRandom`, in URL-safe Base64.
- Without `DATABASE_URL`, `InMemorySeasonStore` keeps the newest 500 seasons. With it, `PostgresSeasonStore` keeps each season as one JSON document in the table `season(id, version, body)`.
- `version` goes up by one with every change. A save only works if the stored version is the one before it, so an old answer can never overwrite a newer one.
- All paths outside `/api` that are not files return `index.html`, so page refresh works.
- The TypeScript types in `web/src/api/types.ts` have the same names as the Java records.

## 8b. Repair workflow

A breakdown is first saved in the season as an open stop. Until its repair is done, no driver can tap and the day stays. The repair has four steps:

1. `solve`: one repair for all open stops, from the earliest of their days.
2. `check`: the checker reads the new plan. If it is not good or there is none, the old plan and dates stay.
3. `stress-test`: the new plan is played through the bad seasons.
4. `publish`: writes the plan and dates, but only if the season still has the version that step 1 read. If not, the workflow starts again.

With `INNGEST_EVENT_KEY` or `INNGEST_DEV=1`, the Inngest function `replan-block` runs these steps and saves each result, so a repair goes on after a restart. Its trigger is `block/disrupted`. Breakdowns within 3 seconds become one run, and each season has at most one run at a time. For each date that changed it sends `promise/changed`. No link or token is sent to Inngest. If Inngest is not set up or can't be reached, the same four steps run inside the request.

| Variable | Use |
| --- | --- |
| `DATABASE_URL` | Postgres, as `postgresql://user:password@host:port/name` |
| `INNGEST_EVENT_KEY`, `INNGEST_SIGNING_KEY` | Inngest Cloud. Set both |
| `INNGEST_DEV=1` | Only for a local Inngest dev server. Its calls are not signed, so never set it on the live site |

## 9. Docker and hosting (steps 1 and 2)

- Three build stages: build `web` with Node and pnpm; build the jar with Maven and Java 21, with the web build copied into `static/`; run on a Java 21 JRE.
- Do not use Alpine images. The solver's native library needs glibc.
- `server.port=${PORT:8080}`. Run as a non-root user.
- Start with `-Xmx384m` on Railway and `-Xmx256m` on Render.
- For local work, the Vite dev server proxies `/api` to `localhost:8080`.

## 10. Screens

**Look:** a wall calendar. The farmer gets one calendar page. Everything else stays quiet. No gradients on text, no glass, no purple, no emoji icons. Fonts: Yatra One for headlines and calendar numbers, Mukta for everything else, with tabular numbers.

| Colour | Hex | Use |
| --- | --- | --- |
| plum | `#2A1026` | Text, headings, top bar, main button |
| aubergine | `#43203D` | Borders, hover, quiet dark panels |
| straw | `#FBDD9A` | Selected item, urgent lot, sky |
| paper | `#FFFAF0` | Page background |
| peacock | `#0B6E6A` | Pakki, and nothing else |
| marigold | `#F6B01E` | Kacchi, and nothing else |
| vermilion | `#D9341A` | Stopped or out of time, and nothing else |
| error | `#8A1C3A` | Error messages |
| soil | `#8A5A34` | Cleared field |
| sand | `#F5E8CB` | Map ground, quiet panels |

Show a "Mock data" label on every screen.

**Front page `/`:** opens on a season with just enough machines, without a form. The block is a 3D scene in plain Three.js (`web/src/scene`), mounted by one React component and loaded on its own. Every field shows "?" until the dates are ready. A switch shows the same season first call first (Today) or with our plan. Stopping a baler stops it on both sides, from day 5 for 4 days. A click on a field opens its card. The sky turns grey as fields run out of time. Below the block: the test seasons of the chosen field, and the answers the solver found over time. Without WebGL the SVG map takes the place of the scene. With reduced motion nothing plays by itself.

**Start `/new`:** name, one sentence, level select, one button, and a large calendar page.

**Board `/season/:id`:** SVG map on the left, panel on the right, day strip below. On a phone, the panel goes under the map. The panel has the two results, the plan switch, the lot list and the next action. The largest number is **Straw not collected**. One main button at a time: Make the plan → Give the dates. Clicking a baler opens a small panel with the stop day (the day on the strip, at least day 1), the length (4 days by default) and **Stop this baler**. The lot list has the same data as the map, so the map is not needed to use the page.

**Race `/season/:id/race`:** PHONE on the left, OURS on the right. One Play button. 16 days take 12 seconds. Both results count up above each map. A tab changes the left side to URGENT, so the comparison is fair. If both collect the same tonnes, say so and show the difference in travel. If ours travels more, show that too.

**Farmer `/f/:token`:** one calendar page with month, day number and weekday. Below it, one sentence and two steps with dates. Hindi by default, with an English tab. It reads the API again every 3 seconds. For an early no, show the reason and the alternative instead of a date.

**Driver `/d/:token`:** one phone page for both kinds of driver. Each baler has its own link and all trucks share one, because trucks are planned as one pool of hours. The board shows the links as QR codes. The page has the season day, the jobs of that day in planned order, a short list for tomorrow, and one large button per job: **Baled** or **Lifted**, with undo. Hindi by default, with an English tab. Lifted has to wait until the lot is baled. A baler driver can also tap **My machine broke**, choose 1 to 7 days, and start the repair. If no repair is found, the old plan and dates stay and the page says so. It reads the API again every 3 seconds. Controls are at least 48 px high.

**Season day:** the board moves it forward. Drivers and farmers read the same day. Jobs of past days count as done, even without a tap, and the board says so.

**Every screen:** a loading state, an error with **Try again**, and a "This season does not exist" page with a button to open a new one. Controls are at least 44 px high.

### How a lot looks on day `d`

Work done on a day shows from the next day. The day strip and the race therefore have one more stop after day 15, called **End** (day 16). There, every lot is clear or missed, so the map matches the straw not collected.

Use the first rule that is true. Every state has a pattern or a mark as well as a colour.

| Rule | State | Look |
| --- | --- | --- |
| `d < readyDay` | `GROWING` | Light green |
| Lifted, and `d > liftDay` | `CLEAR` | Soil brown, white tick |
| `d > sowByDay` | `MISSED` | Grey, diagonal lines, white cross |
| Baled, and `d > baleDay` | `BALED` | Pale straw, three blocks |
| `sowByDay - d ≤ 2` | `URGENT` | Straw yellow, ember outline |
| Otherwise | `READY` | Pale straw, short lines |

This is one pure function, `lotState`, with a Vitest test for each state.

### Motion

Three moments only: the calendar page tears off when a farmer's date moves, the season plays in the race, and a stamp lands on each date that holds. With reduced motion on, show the end state and move the race one day at a time.

## 11. Screen text

| Place | Text |
| --- | --- |
| Start heading | One firm date for every field |
| Start sentence | Tell each farmer when the straw will be gone. Keep that date when a machine breaks. |
| Buttons | Open a mock season · Make the plan · Race the plans · Give the dates · Stop this baler |
| Results | Straw not collected · Total travel |
| Solving | Making the plan. This takes a few seconds. |
| Proven | The solver proved that no plan collects more straw. |
| Not proven | This is the best plan found in the time limit. |
| Repair | {n} of {m} dates hold |
| Pakki | Pakki: held in {n} of 100 test seasons |
| Kacchi | Kacchi, still provisional: held in {n} of 100 test seasons |

| Farmer page | Hindi | English |
| --- | --- | --- |
| Date | आपका खेत इस तारीख तक खाली हो जाएगा। | Your field will be empty by this date. |
| Step 1 | बेलर आएगा | Baler comes |
| Step 2 | ट्रक आएगा | Truck comes |
| Held | आपकी तारीख नहीं बदली है। | Your date did not change. |
| Moved | आपकी तारीख बदल गई है। | Your date changed. |
| Kacchi | यह तारीख अभी पक्की नहीं है। यह बदल सकती है। हमारे अनुमान से, इस तारीख तक आपका खेत खाली होने की संभावना 100 में से {n} है। | This date is not firm yet. It can change. By our estimate, the chance that your field is empty by this date is {n} in 100. |
| Early no | हम इस बार समय पर पराली नहीं उठा सकते। | We cannot remove the straw in time this season. |
| Alternative | आज ही केंद्र से सुपर सीडर के बारे में पूछें। | Ask your centre about a Super Seeder today. |
| Mock | यह नमूना डेटा है। | This is mock data. |

| Early-no reason | Hindi | English |
| --- | --- | --- |
| `NO_BALER` | आपकी बुवाई की तारीख से पहले कोई बेलर खाली नहीं है। | No baler is free before your sowing date. |
| `NO_TRUCK` | आपकी बुवाई की तारीख से पहले कोई ट्रक खाली नहीं है। | No truck is free before your sowing date. |
| `BUYER_FULL` | आपकी बुवाई की तारीख से पहले खरीदार इससे ज़्यादा पराली नहीं ले सकते। | The buyers cannot take more straw before your sowing date. |
| `NO_TIME` | आपकी बुवाई की तारीख से पहले पर्याप्त समय नहीं है। | There is not enough time before your sowing date. |

| Driver page | Hindi | English |
| --- | --- | --- |
| Baler job | गाँठें बन गईं | Baled |
| Truck job | पराली उठा ली | Lifted |
| Undo | वापस लें | Undo |
| Waiting | यहाँ बेलर का काम अभी बाकी है। | The baler is not done here yet. |
| Breakdown | मेरी मशीन खराब हो गई | My machine broke |
| Length | कितने दिन के लिए? | For how many days? |
| Repair runs | नई योजना बन रही है। इसमें कुछ सेकंड लगेंगे। | Re-planning the block. This takes a few seconds. |
| Repaired | आपकी मशीन {from} से {to} तक बंद है। | Your machine is stopped from {from} to {to}. |
| No repair | नई योजना नहीं मिली। पुरानी योजना ही चलेगी। | We found no new plan in time, so the old plan stays. Try again. |

Ojas checks every Hindi line before it goes on the page.
