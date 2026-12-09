# Smart Roster Management System (Calm Ledger)

A browser-based operations roster management tool where an operations manager can configure pods, employees, brands, processes, operating calendars, holidays, and availability; generate a deterministic monthly roster; inspect coverage gaps and conflicts; edit cells with live validation; and preview/apply post-generation schedule changes.

---

## Tech Stack

- **Backend:** Java 21, Spring Boot 3.4, Spring Web, Spring Data JPA, Bean Validation, Flyway, PostgreSQL, springdoc-openapi, JUnit 5
- **Frontend:** Next.js 15 (App Router), TypeScript, Tailwind CSS (Calm Ledger tokens), TanStack Query, Lucide Icons
- **Infrastructure:** Docker Compose (local Postgres 16), multi-stage `backend/Dockerfile` (Render/Railway), Vercel (frontend)

---

## Local Setup & Run

### 1. Start PostgreSQL
```bash
cp .env.example .env
docker compose up -d
```

### 2. Run Backend (Spring Boot)
Flyway automatically creates the schema (`V1__init_schema.sql`) and seeds the December 2026 demo dataset (`V2__seed_demo_data.sql`) on startup.
```bash
cd backend
cp .env.example .env
mvn spring-boot:run
```
- API base: `http://localhost:8080/api`
- Swagger / OpenAPI UI: `http://localhost:8080/swagger-ui.html`
- Run JUnit 5 tests: `mvn test`

### 3. Run Frontend (Next.js)
```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev
```
- Open `http://localhost:3000`

---

## Cloud Deployment

- **Postgres (Neon or Railway):** Provision a PostgreSQL 16 database and copy its JDBC URL, username, and password.
- **Backend (Render or Railway):** Deploy `/backend` using `backend/Dockerfile`. Set:
  - `SPRING_DATASOURCE_URL`
  - `SPRING_DATASOURCE_USERNAME`
  - `SPRING_DATASOURCE_PASSWORD`
  - `CORS_ALLOWED_ORIGINS` (your Vercel frontend URL, e.g. `https://your-app.vercel.app`)
- **Frontend (Vercel):** Deploy `/frontend` with root directory `frontend` and set:
  - `NEXT_PUBLIC_API_URL=https://your-backend-url/api`

---

## Demo Scenario Walkthrough (December 2026)

1. Go to **Generate Roster** (`/generate`) and click **Generate Roster** for `2026-12`. The engine creates the roster and surfaces deliberate conflicts (e.g., `MULTI_BRAND_GAP`, `COVERAGE_GAP`, `SINGLE_RESOURCE_UNAVAILABLE`).
2. Go to **Roster** (`/roster`) → **Brand** tab → select **AuraSkin** (`ALL_365` single-resource brand) to inspect its daily coverage strip (`1/1` vs `0/1` on weekly offs).
3. Go to **Changes** (`/changes`), select **Vikram Singh** (AuraSkin's sole primary resource) on a required day (e.g. `2026-12-16`), choose **Approved Leave (L)**, and click **Preview Impact**.
4. The preview flags the **AuraSkin CS** gap (`0/1`) and lists **Sneha Kapoor** (`Designated backup • Same pod`) as the top suggested cover.
5. Select **Sneha Kapoor** and click **Apply Change**. Coverage turns green (`1/1`), only `2026-12-16` is touched, `LOCKED` entries remain intact, and the audit trail appears in **Change Log**.

---

## Architecture & Scheduling Engine Flow

```text
Setup Data (DB) ──▶ RosterInput (pure Java)
                       │
                       ▼
  1. DemandCalculator  ──▶ Operating calendar + day rules -> required staff per (process, date)
  2. Lock Fixed        ──▶ Approved LEAVE / COMP_OFF -> LOCKED
  3. Mark Closed Days  ──▶ Closed on all assigned processes -> HOLIDAY or WEEKLY_OFF
  4. Place Weekly Offs ──▶ 7-day blocks, most-constrained employees first, scored by preference/surplus/fairness
  5. Repair Pass       ──▶ Swap movable GENERATED offs to surplus days (never touches LOCKED/MANUAL)
  6. RosterValidator   ──▶ Detect mandatory/preference conflicts + SuggestionEngine (top 3 fixes)
                       │
                       ▼
                  RosterOutput ──▶ Persisted to roster_entry, conflict, change_log
```

The engine lives in `com.rooster.engine` with zero Spring/JPA imports behind the `RosterGenerator` interface, allowing an OR-Tools CP-SAT solver to be swapped in later without changing services or controllers.

---

## Assumptions Made

1. **One status per employee per day:** An employee has a single daily status (`WORKING`, `WEEKLY_OFF`, `HOLIDAY`, `LEAVE`, `COMP_OFF`) across all processes they are assigned to.
2. **7-day week blocks:** Weekly off quotas (`offs_per_week`, default `1`) are evaluated on full 7-day blocks (`1-7`, `8-14`, `15-21`, `22-28`); trailing partial days (`29-31`) are not penalized for missing a full week's off.
3. **Brand vs. Process calendar inheritance:** A process inherits its brand's `calendar_type` unless explicitly overridden on `process.calendar_type`.
4. **Public holiday scoping:** A holiday with `applies_to_all = true` applies to all non-`ALL_365` brands; otherwise it only applies to brands linked in `holiday_brand`.
5. **Locking semantics:** `APPROVED` `LEAVE` and `COMP_OFF` entries have `source = LOCKED` and are never moved by generation, repair passes, or post-generation changes. Manual grid edits receive `source = MANUAL`.

---

## "Tell Us How You Think" — 8 Design Answers

1. **Why separate operating calendars from employee schedules?**
   Operating calendars express *demand* (when a brand/process must be staffed), whereas `roster_entry` expresses *supply* (what an employee is doing). Keeping them separate means changing a holiday or Monday rule immediately recalculates coverage gaps without rewriting employee schedules.
2. **Why keep the scheduling engine pure Java behind `RosterGenerator`?**
   Zero Spring/JPA dependencies make the engine deterministic, sub-millisecond in unit tests, and easy to replace with a constraint solver (e.g., OR-Tools CP-SAT) without touching controllers, DTOs, or database code.
3. **How do you guarantee deterministic rosters?**
   All collections (employees, processes, candidate days) are sorted by stable IDs/dates before iteration, with deterministic tie-breaking, so identical inputs always produce the exact same grid and conflict list.
4. **Why never hide conflicts or fail generation when constraints are impossible?**
   In operations, an impossible constraint (e.g., a 365-day single-resource brand where the sole employee takes a weekly off or leave) is a real staffing decision, not a 500 error. Returning the grid with plain-English `MANDATORY` conflicts and ranked `SuggestedFix` options lets the manager resolve it explicitly.
5. **How do you handle post-generation changes without disrupting the whole month?**
   `POST /changes/preview` and `POST /changes/apply` mutate only the affected date range, preserve `LOCKED` and `MANUAL` entries, optionally apply a suggested backup employee, re-run `RosterValidator`, and append an immutable audit row to `change_log`.
6. **How do you prevent accidental publishing of broken rosters?**
   `POST /rosters/{id}/publish` blocks publishing whenever any `MANDATORY` conflict is open unless the manager explicitly supplies an `overrideReason`, which is persisted on the `roster` record and logged.
7. **Why use `React.memo` and reusable components on the frontend?**
   Even though 32 employees × 31 days is ~1,000 cells, memoising `RosterCell` prevents full-grid re-renders on hover/focus, and reusing one `RosterGrid` across Company, Pod, Brand, Process, and Employee tabs guarantees consistent coverage rows and edit behavior.
8. **How do you ensure accessibility beyond color?**
   Every cell pairs its Calm Ledger color token with an explicit short text code (`W`, `WO`, `PH`, `L`, `CO`) and CSS diagonal stripe patterns (`.stripe-wo`, `.stripe-ph`), while gap cells use both `#FBDADA` fill and a thick `#B91C1C` border.
