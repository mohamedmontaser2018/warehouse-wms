-- Warehouse Management System - initial schema
-- Naming convention: snake_case tables/columns, BIGSERIAL surrogate keys.
-- Every business table carries: id, created_at, created_by, updated_at, updated_by, status, version.

-- =========================================================================
-- RBAC
-- =========================================================================
CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(100) NOT NULL UNIQUE,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(200) NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE roles (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(300),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE permissions (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(300),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE user_roles (
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id         BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id         BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id   BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE refresh_tokens (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash      VARCHAR(255) NOT NULL UNIQUE,
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT REFERENCES users(id),
    entity          VARCHAR(100) NOT NULL,
    entity_id       BIGINT NOT NULL,
    action          VARCHAR(50) NOT NULL,
    old_value       TEXT,
    new_value       TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- =========================================================================
-- Facility structure
-- =========================================================================
CREATE TABLE warehouses (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(50) NOT NULL UNIQUE,
    name            VARCHAR(200) NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE zones (
    id              BIGSERIAL PRIMARY KEY,
    warehouse_id    BIGINT NOT NULL REFERENCES warehouses(id),
    code            VARCHAR(50) NOT NULL,
    name            VARCHAR(200) NOT NULL,
    zone_type       VARCHAR(30) NOT NULL DEFAULT 'STORAGE',
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (warehouse_id, code)
);

CREATE TABLE subinventories (
    id              BIGSERIAL PRIMARY KEY,
    warehouse_id    BIGINT NOT NULL REFERENCES warehouses(id),
    code            VARCHAR(50) NOT NULL,
    name            VARCHAR(200) NOT NULL,
    subinventory_type VARCHAR(30) NOT NULL DEFAULT 'GENERAL',
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (warehouse_id, code)
);

-- current_quantity is a denormalized, transactionally-maintained aggregate
-- of everything currently stored in this locator (summed across items). It
-- exists specifically so put-away can enforce a capacity guard with a single
-- atomic guarded UPDATE (see PutAwayService) instead of an aggregate query
-- racing against concurrent writers.
CREATE TABLE locators (
    id              BIGSERIAL PRIMARY KEY,
    subinventory_id BIGINT NOT NULL REFERENCES subinventories(id),
    zone_id         BIGINT REFERENCES zones(id),
    code            VARCHAR(50) NOT NULL,
    max_capacity    NUMERIC(18,4),
    current_quantity NUMERIC(18,4) NOT NULL DEFAULT 0,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (subinventory_id, code),
    CONSTRAINT chk_locator_capacity CHECK (max_capacity IS NULL OR current_quantity <= max_capacity),
    CONSTRAINT chk_locator_nonneg CHECK (current_quantity >= 0)
);

-- =========================================================================
-- Item master, lots, serials
-- =========================================================================
CREATE TABLE items (
    id              BIGSERIAL PRIMARY KEY,
    sku             VARCHAR(50) NOT NULL UNIQUE,
    barcode         VARCHAR(100) NOT NULL UNIQUE,
    name            VARCHAR(200) NOT NULL,
    description     VARCHAR(500),
    uom             VARCHAR(20) NOT NULL DEFAULT 'EA',
    category        VARCHAR(50),
    lot_controlled  BOOLEAN NOT NULL DEFAULT FALSE,
    serial_controlled BOOLEAN NOT NULL DEFAULT FALSE,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE lots (
    id              BIGSERIAL PRIMARY KEY,
    item_id         BIGINT NOT NULL REFERENCES items(id),
    lot_number      VARCHAR(100) NOT NULL,
    expiry_date     DATE,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (item_id, lot_number)
);

CREATE TABLE serial_numbers (
    id              BIGSERIAL PRIMARY KEY,
    item_id         BIGINT NOT NULL REFERENCES items(id),
    serial_number   VARCHAR(100) NOT NULL UNIQUE,
    locator_id      BIGINT REFERENCES locators(id),
    serial_status   VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

-- =========================================================================
-- Receiving (ASN/receipt header stands in for the inbound PO/ASN document)
-- =========================================================================
CREATE TABLE receipts (
    id                  BIGSERIAL PRIMARY KEY,
    receipt_number      VARCHAR(50) NOT NULL UNIQUE,
    warehouse_id        BIGINT NOT NULL REFERENCES warehouses(id),
    reference_number    VARCHAR(100),
    supplier_name       VARCHAR(200),
    received_by         BIGINT REFERENCES users(id),
    receipt_status      VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE receipt_lines (
    id                  BIGSERIAL PRIMARY KEY,
    receipt_id          BIGINT NOT NULL REFERENCES receipts(id) ON DELETE CASCADE,
    item_id             BIGINT NOT NULL REFERENCES items(id),
    lot_id              BIGINT REFERENCES lots(id),
    quantity_expected   NUMERIC(18,4),
    quantity_received   NUMERIC(18,4) NOT NULL DEFAULT 0,
    quantity_put_away   NUMERIC(18,4) NOT NULL DEFAULT 0,
    line_status         VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_putaway_not_over_received CHECK (quantity_put_away <= quantity_received)
);

-- =========================================================================
-- Inventory: transactions (immutable movement log) and on-hand balances
-- =========================================================================
CREATE TABLE inventory_transactions (
    id                  BIGSERIAL PRIMARY KEY,
    item_id             BIGINT NOT NULL REFERENCES items(id),
    warehouse_id        BIGINT NOT NULL REFERENCES warehouses(id),
    locator_id          BIGINT REFERENCES locators(id),
    transaction_type    VARCHAR(30) NOT NULL,
    quantity            NUMERIC(18,4) NOT NULL,
    old_quantity        NUMERIC(18,4),
    new_quantity        NUMERIC(18,4),
    source_type         VARCHAR(30) NOT NULL,
    source_id           BIGINT,
    notes               VARCHAR(500),
    status              VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

-- The centerpiece balance table. Mutated exclusively through guarded/atomic
-- SQL (see PutAwayRepository#putAway and OnhandRepository#tryAllocate) so
-- that concurrent scans/allocations against the same item+locator can never
-- lose an update or push allocated_quantity past quantity.
CREATE TABLE onhand (
    id                  BIGSERIAL PRIMARY KEY,
    item_id             BIGINT NOT NULL REFERENCES items(id),
    locator_id          BIGINT NOT NULL REFERENCES locators(id),
    quantity            NUMERIC(18,4) NOT NULL DEFAULT 0,
    allocated_quantity  NUMERIC(18,4) NOT NULL DEFAULT 0,
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_onhand_item_locator UNIQUE (item_id, locator_id),
    CONSTRAINT chk_onhand_nonneg CHECK (quantity >= 0 AND allocated_quantity >= 0),
    CONSTRAINT chk_onhand_not_overallocated CHECK (allocated_quantity <= quantity)
);

-- =========================================================================
-- Transfers (locator to locator, simple planned-movement workflow)
-- =========================================================================
CREATE TABLE transfer_orders (
    id                  BIGSERIAL PRIMARY KEY,
    transfer_number     VARCHAR(50) NOT NULL UNIQUE,
    warehouse_id        BIGINT NOT NULL REFERENCES warehouses(id),
    transfer_status     VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    requested_by        BIGINT REFERENCES users(id),
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE transfer_order_lines (
    id                  BIGSERIAL PRIMARY KEY,
    transfer_order_id   BIGINT NOT NULL REFERENCES transfer_orders(id) ON DELETE CASCADE,
    item_id             BIGINT NOT NULL REFERENCES items(id),
    from_locator_id     BIGINT NOT NULL REFERENCES locators(id),
    to_locator_id       BIGINT NOT NULL REFERENCES locators(id),
    quantity            NUMERIC(18,4) NOT NULL CHECK (quantity > 0),
    line_status         VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

-- =========================================================================
-- Picking, packing, shipping
-- =========================================================================
CREATE TABLE pick_orders (
    id                  BIGSERIAL PRIMARY KEY,
    pick_order_number   VARCHAR(50) NOT NULL UNIQUE,
    warehouse_id        BIGINT NOT NULL REFERENCES warehouses(id),
    order_type          VARCHAR(30) NOT NULL DEFAULT 'SALES',
    pick_status         VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    requested_by        BIGINT REFERENCES users(id),
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE pick_order_lines (
    id                  BIGSERIAL PRIMARY KEY,
    pick_order_id       BIGINT NOT NULL REFERENCES pick_orders(id) ON DELETE CASCADE,
    item_id             BIGINT NOT NULL REFERENCES items(id),
    quantity_requested  NUMERIC(18,4) NOT NULL CHECK (quantity_requested > 0),
    quantity_allocated  NUMERIC(18,4) NOT NULL DEFAULT 0,
    quantity_picked     NUMERIC(18,4) NOT NULL DEFAULT 0,
    line_status         VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_pick_line_not_overallocated CHECK (quantity_allocated <= quantity_requested)
);

-- Detail of exactly which onhand row(s) (i.e. which locator) a pick order
-- line's allocation was reserved from. A single line can span more than one
-- locator when no single locator holds enough available quantity (a partial
-- split across locators) - this is what lets the concurrency test's "or a
-- partial split" case have a real, queryable outcome.
CREATE TABLE pick_order_line_allocations (
    id                  BIGSERIAL PRIMARY KEY,
    pick_order_line_id  BIGINT NOT NULL REFERENCES pick_order_lines(id) ON DELETE CASCADE,
    onhand_id           BIGINT NOT NULL REFERENCES onhand(id),
    item_id             BIGINT NOT NULL REFERENCES items(id),
    locator_id          BIGINT NOT NULL REFERENCES locators(id),
    quantity            NUMERIC(18,4) NOT NULL CHECK (quantity > 0),
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE shipments (
    id                  BIGSERIAL PRIMARY KEY,
    shipment_number     VARCHAR(50) NOT NULL UNIQUE,
    pick_order_id       BIGINT NOT NULL REFERENCES pick_orders(id),
    warehouse_id        BIGINT NOT NULL REFERENCES warehouses(id),
    shipment_status     VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    shipped_by          BIGINT REFERENCES users(id),
    shipped_at          TIMESTAMPTZ,
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE shipment_lines (
    id                  BIGSERIAL PRIMARY KEY,
    shipment_id         BIGINT NOT NULL REFERENCES shipments(id) ON DELETE CASCADE,
    pick_order_line_id  BIGINT NOT NULL REFERENCES pick_order_lines(id),
    item_id             BIGINT NOT NULL REFERENCES items(id),
    locator_id          BIGINT NOT NULL REFERENCES locators(id),
    quantity_shipped    NUMERIC(18,4) NOT NULL CHECK (quantity_shipped > 0),
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

-- =========================================================================
-- Cycle counting
-- =========================================================================
CREATE TABLE cycle_counts (
    id                  BIGSERIAL PRIMARY KEY,
    cycle_count_number  VARCHAR(50) NOT NULL UNIQUE,
    warehouse_id        BIGINT NOT NULL REFERENCES warehouses(id),
    count_status        VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    counted_by          BIGINT REFERENCES users(id),
    posted_by           BIGINT REFERENCES users(id),
    posted_at           TIMESTAMPTZ,
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE cycle_count_lines (
    id                  BIGSERIAL PRIMARY KEY,
    cycle_count_id      BIGINT NOT NULL REFERENCES cycle_counts(id) ON DELETE CASCADE,
    item_id             BIGINT NOT NULL REFERENCES items(id),
    locator_id          BIGINT NOT NULL REFERENCES locators(id),
    system_quantity     NUMERIC(18,4) NOT NULL,
    counted_quantity    NUMERIC(18,4),
    variance            NUMERIC(18,4),
    line_status         VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_locators_subinventory ON locators(subinventory_id);
CREATE INDEX idx_items_barcode ON items(barcode);
CREATE INDEX idx_receipt_lines_receipt ON receipt_lines(receipt_id);
CREATE INDEX idx_inv_txn_item ON inventory_transactions(item_id);
CREATE INDEX idx_inv_txn_source ON inventory_transactions(source_type, source_id);
CREATE INDEX idx_onhand_item ON onhand(item_id);
CREATE INDEX idx_onhand_locator ON onhand(locator_id);
CREATE INDEX idx_pick_order_lines_order ON pick_order_lines(pick_order_id);
CREATE INDEX idx_pick_allocations_line ON pick_order_line_allocations(pick_order_line_id);
CREATE INDEX idx_cycle_count_lines_count ON cycle_count_lines(cycle_count_id);
CREATE INDEX idx_audit_entity ON audit_logs(entity, entity_id);
