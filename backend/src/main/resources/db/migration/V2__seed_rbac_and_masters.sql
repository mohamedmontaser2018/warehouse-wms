-- Seed RBAC and minimal master/reference data so the application boots into
-- a usable state and the smoke test / mobile app have real records to scan
-- against (ITEM-10021 is the barcode used throughout the README/smoke test).

INSERT INTO permissions (code, description) VALUES
    ('ITEM_VIEW', 'View items'),
    ('ITEM_MANAGE', 'Create/update items'),
    ('MASTERDATA_VIEW', 'View warehouses/zones/subinventories/locators'),
    ('MASTERDATA_MANAGE', 'Manage warehouses/zones/subinventories/locators'),
    ('RECEIPT_CREATE', 'Create receipts and receipt lines'),
    ('RECEIPT_VIEW', 'View receipts'),
    ('PUTAWAY_EXECUTE', 'Scan items into a locator during put-away'),
    ('TRANSFER_CREATE', 'Create locator-to-locator transfer orders'),
    ('TRANSFER_VIEW', 'View transfer orders'),
    ('PICK_CREATE', 'Create pick orders'),
    ('PICK_ALLOCATE', 'Allocate on-hand inventory to a pick order'),
    ('PICK_EXECUTE', 'Confirm a physical pick and ship'),
    ('PICK_VIEW', 'View pick orders'),
    ('SHIPMENT_CREATE', 'Create/ship shipments'),
    ('SHIPMENT_VIEW', 'View shipments'),
    ('CYCLECOUNT_CREATE', 'Create cycle counts'),
    ('CYCLECOUNT_COUNT', 'Enter counted quantities'),
    ('CYCLECOUNT_POST', 'Post cycle count variances as inventory adjustments'),
    ('CYCLECOUNT_VIEW', 'View cycle counts'),
    ('INVENTORY_VIEW', 'View on-hand inventory and transaction history'),
    ('USER_MANAGE', 'Manage users, roles and permissions');

INSERT INTO roles (name, description) VALUES
    ('ADMIN', 'System administrator'),
    ('WAREHOUSE_MANAGER', 'Manages master data, cycle counts, pick/transfer orders'),
    ('WAREHOUSE_WORKER', 'Barcode-driven receiving, put-away, picking, cycle counting'),
    ('VIEWER', 'Read-only access');

-- ADMIN: everything
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'ADMIN';

-- WAREHOUSE_MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'WAREHOUSE_MANAGER'
  AND p.code IN ('ITEM_VIEW', 'ITEM_MANAGE', 'MASTERDATA_VIEW', 'MASTERDATA_MANAGE',
                 'RECEIPT_VIEW', 'TRANSFER_CREATE', 'TRANSFER_VIEW', 'PICK_CREATE', 'PICK_VIEW',
                 'SHIPMENT_VIEW', 'CYCLECOUNT_CREATE', 'CYCLECOUNT_POST', 'CYCLECOUNT_VIEW', 'INVENTORY_VIEW');

-- WAREHOUSE_WORKER: the barcode-scanning shop floor role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'WAREHOUSE_WORKER'
  AND p.code IN ('ITEM_VIEW', 'MASTERDATA_VIEW', 'RECEIPT_CREATE', 'RECEIPT_VIEW', 'PUTAWAY_EXECUTE',
                 'TRANSFER_VIEW', 'PICK_CREATE', 'PICK_ALLOCATE', 'PICK_EXECUTE', 'PICK_VIEW',
                 'SHIPMENT_CREATE', 'SHIPMENT_VIEW', 'CYCLECOUNT_COUNT', 'CYCLECOUNT_VIEW', 'INVENTORY_VIEW');

-- VIEWER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'VIEWER' AND p.code LIKE '%_VIEW';

-- Seed users. Password for all seed users is "Password123!" (bcrypt hash below).
INSERT INTO users (username, email, password_hash, full_name, enabled) VALUES
    ('admin', 'admin@warehouse-wms.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'System Administrator', true),
    ('wmanager', 'manager@warehouse-wms.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'Wendy Manager', true),
    ('wworker', 'worker@warehouse-wms.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'Wes Worker', true),
    ('wworker2', 'worker2@warehouse-wms.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'Wilma Worker', true),
    ('viewer', 'viewer@warehouse-wms.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'Val Viewer', true);

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.username = 'admin' AND r.name = 'ADMIN';
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.username = 'wmanager' AND r.name = 'WAREHOUSE_MANAGER';
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.username IN ('wworker', 'wworker2') AND r.name = 'WAREHOUSE_WORKER';
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.username = 'viewer' AND r.name = 'VIEWER';

-- Master data: one warehouse, three zones, one general subinventory, a
-- handful of locators (one deliberately small max_capacity for the put-away
-- capacity-guard test/demo), and three barcoded items.
INSERT INTO warehouses (code, name) VALUES ('WH-MAIN', 'Main Distribution Warehouse');

INSERT INTO zones (warehouse_id, code, name, zone_type)
SELECT w.id, 'RECV', 'Receiving Dock', 'RECEIVING' FROM warehouses w WHERE w.code = 'WH-MAIN';
INSERT INTO zones (warehouse_id, code, name, zone_type)
SELECT w.id, 'STORE', 'Bulk Storage', 'STORAGE' FROM warehouses w WHERE w.code = 'WH-MAIN';
INSERT INTO zones (warehouse_id, code, name, zone_type)
SELECT w.id, 'PICK', 'Pick Face', 'PICKING' FROM warehouses w WHERE w.code = 'WH-MAIN';

INSERT INTO subinventories (warehouse_id, code, name, subinventory_type)
SELECT w.id, 'GENERAL', 'General Stores', 'GENERAL' FROM warehouses w WHERE w.code = 'WH-MAIN';

INSERT INTO locators (subinventory_id, zone_id, code, max_capacity)
SELECT s.id, z.id, 'A-01-01', 500
FROM subinventories s JOIN zones z ON z.warehouse_id = s.warehouse_id AND z.code = 'STORE'
WHERE s.code = 'GENERAL';

INSERT INTO locators (subinventory_id, zone_id, code, max_capacity)
SELECT s.id, z.id, 'A-01-02', 500
FROM subinventories s JOIN zones z ON z.warehouse_id = s.warehouse_id AND z.code = 'STORE'
WHERE s.code = 'GENERAL';

-- Deliberately small capacity so a capacity-guard rejection is easy to
-- demonstrate/test without needing hundreds of units.
INSERT INTO locators (subinventory_id, zone_id, code, max_capacity)
SELECT s.id, z.id, 'A-01-03', 10
FROM subinventories s JOIN zones z ON z.warehouse_id = s.warehouse_id AND z.code = 'STORE'
WHERE s.code = 'GENERAL';

INSERT INTO locators (subinventory_id, zone_id, code, max_capacity)
SELECT s.id, z.id, 'PICK-01', NULL
FROM subinventories s JOIN zones z ON z.warehouse_id = s.warehouse_id AND z.code = 'PICK'
WHERE s.code = 'GENERAL';

INSERT INTO items (sku, barcode, name, description, uom, category) VALUES
    ('SKU-10021', 'ITEM-10021', '14-inch Business Laptop', 'Business-class laptop, 14-inch display', 'EA', 'ELECTRONICS'),
    ('SKU-10022', 'ITEM-10022', 'Wireless Mouse', 'Bluetooth wireless mouse', 'EA', 'ELECTRONICS'),
    ('SKU-10023', 'ITEM-10023', 'A4 Printer Paper (Box of 5 Reams)', 'A4 printer paper, box of 5 reams', 'BOX', 'OFFICE_SUPPLIES');
