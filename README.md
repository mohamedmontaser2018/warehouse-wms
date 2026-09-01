# Warehouse WMS

A barcode-driven Warehouse Management System: receiving, put-away, picking, packing,
shipping and cycle counting, built around two guarded, race-safe database operations
that are the actual point of this project.

Stack: **Spring Boot 4 / Java 22** (backend) · **Next.js / TypeScript / Tailwind** (web
back-office) · **Flutter / Dart / Riverpod** (mobile — the primary UX, since barcode
scanning is inherently a mobile workflow) · **PostgreSQL** · **Flyway** · **JWT auth +
RBAC**.

## The centerpiece: two guarded operations that cannot lose a race

Everything else in this project (screens, CRUD, reports) exists in service of these two
pieces of correctness-critical logic, both implemented as single, atomic, guarded SQL
statements rather than an application-level read-check-write that a race condition could
slip through.

### 1. Scan-driven put-away — locator capacity guard + atomic on-hand accumulation

A worker scans an item's barcode, scans the destination locator, enters a quantity, and
submits (`POST /api/putaway`). In one transaction, `PutAwayService` does:

1. **Guarded over-putaway check**: `UPDATE receipt_lines SET quantity_put_away =
   quantity_put_away + :qty WHERE quantity_put_away + :qty <= quantity_received`. Zero
   rows updated → reject (can't put away more than was ever received on this line).
2. **THE capacity guard**: `UPDATE locators SET current_quantity = current_quantity +
   :qty WHERE current_quantity + :qty <= max_capacity`. `locators.current_quantity` is a
   transactionally-maintained aggregate of everything stored there, across every item.
   Postgres row-locks this UPDATE; a second, concurrent scan against the SAME locator
   blocks until the first commits, then re-evaluates the guard against the post-commit
   value — so two racing scans that would *together* exceed capacity (even though
   neither alone would) can never both succeed.
3. **Atomic on-hand upsert**: `INSERT INTO onhand (item_id, locator_id, quantity, ...)
   VALUES (...) ON CONFLICT (item_id, locator_id) DO UPDATE SET quantity = onhand.quantity
   + EXCLUDED.quantity`. Two concurrent scans into the same item/locator both durably
   accumulate — no lost update, because there is no separate read-then-write step for a
   second transaction to race against.

Proven by `PutAwayConcurrencyTest`: two threads racing 6-unit put-aways into the same
locator with plenty of capacity both succeed and the total is exactly 12 (no lost
update); the same race against a 10-unit-capacity locator lets exactly one win and
rejects the other with `CapacityExceededException`, landing on exactly 6 — never 12,
never 0.

### 2. Pick-order allocation — reservation without double-picking

Creating a pick order line immediately tries to allocate on-hand for it
(`PickOrderService#allocateLine`), one candidate locator at a time
(richest-available-first), via:

```sql
UPDATE onhand SET allocated_quantity = allocated_quantity + :qty
 WHERE id = :onhandId AND quantity - allocated_quantity >= :qty
```

Re-evaluated against whatever is currently committed for that exact row — two pick
orders racing for the same item can never together allocate more than physically
exists. If a fixed-size attempt fails (a racing allocation took some, not necessarily
all, of what looked available), the guard is retried against the row's *fresh* available
quantity rather than giving up, so a race resolves as a clean split (one side gets 6, the
other gets exactly the 4 that's left) instead of stranding stock. If no single locator has
enough, the request is satisfied by splitting across locators (`pick_order_line_allocations`).

Proven by `PickAllocationConcurrencyTest`: two pick orders racing for 6 units each
against a single 10-unit on-hand row — the total allocated across both, and
`onhand.allocated_quantity`, land on exactly 10, and `allocated_quantity` never exceeds
`quantity` at any point, under a real two-thread/two-connection race against Postgres.

### 3. Cycle count reconciliation — audited, exact correction

Posting a counted variance (`CycleCountService#postCycleCount`) corrects `onhand.quantity`
to the counted value via a guarded UPDATE keyed on the quantity observed right before
posting — if on-hand moved since the count was taken, posting is rejected rather than
silently overwriting a newer value — and writes a real `inventory_transactions` row
(`type=CYCLE_COUNT_ADJUSTMENT`, with `old_quantity`/`new_quantity`), so on-hand is
corrected exactly and the adjustment is queryable and explained.

Proven by `CycleCountReconciliationTest`: a 15→12 variance ends with on-hand at exactly
12, one `CYCLE_COUNT_ADJUSTMENT` transaction row (`old=15, new=12, quantity=-3`), and a
queryable `audit_logs` entry for the posting action.

## Domain model

`items` (barcode/SKU), `warehouses`, `zones`, `subinventories`, `locators` (with
`max_capacity`/`current_quantity`), `lots`, `serial_numbers`, `receipts`/`receipt_lines`,
`inventory_transactions` (immutable movement log), `onhand` (the balance table both
centerpieces mutate), `transfer_orders`/`transfer_order_lines`, `pick_orders`/
`pick_order_lines`/`pick_order_line_allocations`, `shipments`/`shipment_lines`,
`cycle_counts`/`cycle_count_lines` — plus RBAC (`users`, `roles`, `permissions`,
`user_roles`, `role_permissions`) and `audit_logs`. Every business table carries `id,
created_at, created_by, updated_at, updated_by, status, version`.

Operational flow: **Receiving** (`POST /api/receipts`) → **Put-Away** (scan, `POST
/api/putaway`) → **Storage** → **Picking** (`POST /api/pick-orders`, auto-allocates) →
**Packing/Shipping** (`POST /api/pick-orders/{id}/confirm-pick` then `.../ship`), with
**Cycle Counting** and **Transfers** as parallel inventory-integrity workflows.

## RBAC

Roles: `ADMIN` (all permissions), `WAREHOUSE_MANAGER` (master data, cycle count
create/post, oversight), `WAREHOUSE_WORKER` (the barcode-scanning shop-floor role:
receiving, put-away, pick allocate/execute, cycle count entry), `VIEWER` (read-only).
Seed users (password `Password123!`): `admin`, `wmanager`, `wworker`, `wworker2`,
`viewer`.

## Repository layout

```
backend/    Spring Boot 4 / Java 22 — config, security, controller, service, repository,
            entity, dto, mapper, validation, exception, specification, integration,
            reporting, audit, notification
frontend/   Next.js / TypeScript / Tailwind — back-office web app (dashboard, receipts,
            pick orders, cycle counts, master data)
mobile/     Flutter / Dart / Riverpod — the barcode-scanning field app (the primary UX):
            core/{api,database,auth,routing,theme,utils},
            features/{authentication,scanning,receiving,putaway,picking,cycle_count,profile}
```

## Running it

### Backend

```bash
# Postgres: create warehouse_wms and warehouse_wms_test databases/role first
cd backend
./gradlew bootRun          # http://localhost:8080, Swagger UI at /swagger-ui.html
./gradlew test             # real JUnit tests against warehouse_wms_test (no mocks)
```

### Frontend

```bash
cd frontend
npm install
npm run dev                # http://localhost:3000
```

### Mobile

```bash
cd mobile
flutter pub get
flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080   # Android emulator -> host
flutter analyze
flutter test
```

### Docker Compose (all three + Postgres)

```bash
docker compose up --build
```

## CI

GitHub Actions (`.github/workflows/ci.yml`) runs all three: backend build+test against a
real Postgres service container, frontend lint+build, mobile analyze+test.
