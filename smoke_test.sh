#!/bin/bash
set -e
BASE=http://localhost:8080

echo "=================================================================="
echo "WAREHOUSE WMS SMOKE TEST"
echo "=================================================================="

login() {
  curl -s -X POST "$BASE/api/auth/login" -H "Content-Type: application/json" \
    -d "{\"username\":\"$1\",\"password\":\"Password123!\"}" | python -c "import sys,json;print(json.load(sys.stdin)['accessToken'])"
}

echo
echo "--- 1. Login as wworker, wmanager ---"
WORKER=$(login wworker)
MANAGER=$(login wmanager)
echo "wworker token:  ${WORKER:0:24}..."
echo "wmanager token: ${MANAGER:0:24}..."

echo
echo "--- 2. Master data: warehouse, subinventory, locator ---"
WAREHOUSE_ID=$(curl -s "$BASE/api/master-data/warehouses" -H "Authorization: Bearer $WORKER" | python -c "import sys,json;print(json.load(sys.stdin)[0]['id'])")
SUB_ID=$(curl -s "$BASE/api/master-data/warehouses/$WAREHOUSE_ID/subinventories" -H "Authorization: Bearer $WORKER" | python -c "import sys,json;print(json.load(sys.stdin)[0]['id'])")
echo "warehouse=$WAREHOUSE_ID subinventory=$SUB_ID"

echo
echo "--- 3. Scan item ITEM-10021 (before any stock exists) ---"
curl -s "$BASE/api/items/scan/ITEM-10021" -H "Authorization: Bearer $WORKER"
echo

echo
echo "--- 4. wworker receives an ASN: 30 units of ITEM-10021 ---"
RECEIPT_JSON=$(curl -s -X POST "$BASE/api/receipts" -H "Authorization: Bearer $WORKER" -H "Content-Type: application/json" \
  -d '{"warehouseId":'"$WAREHOUSE_ID"',"referenceNumber":"ASN-SMOKE-1","supplierName":"Acme Supply","lines":[{"itemBarcode":"ITEM-10021","quantityExpected":30,"quantityReceived":30}]}')
echo "$RECEIPT_JSON"
RECEIPT_LINE_ID=$(echo "$RECEIPT_JSON" | python -c "import sys,json;print(json.load(sys.stdin)['lines'][0]['id'])")
echo "Receipt line id=$RECEIPT_LINE_ID"

echo
echo "--- 5. Create a fresh locator with capacity 1000 (via a transfer-order-free direct DB seed is not exposed;"
echo "        use the seeded A-01-01 locator (max_capacity 500) instead) ---"
LOCATOR_CODE="A-01-01"

echo
echo "--- 6. Scan-based put-away: put away all 30 units into $LOCATOR_CODE ---"
curl -s -X POST "$BASE/api/putaway" -H "Authorization: Bearer $WORKER" -H "Content-Type: application/json" \
  -d '{"itemBarcode":"ITEM-10021","receiptLineId":'"$RECEIPT_LINE_ID"',"locatorCode":"'"$LOCATOR_CODE"'","subinventoryId":'"$SUB_ID"',"quantity":30}'
echo

echo
echo "--- 7. Scan ITEM-10021 again - now shows on-hand + locator ---"
curl -s "$BASE/api/items/scan/ITEM-10021" -H "Authorization: Bearer $WORKER"
echo

echo
echo "--- 8. Put-away capacity guard: attempt to put away 10000 units (expect 409 CAPACITY_EXCEEDED) ---"
RECEIPT2_JSON=$(curl -s -X POST "$BASE/api/receipts" -H "Authorization: Bearer $WORKER" -H "Content-Type: application/json" \
  -d '{"warehouseId":'"$WAREHOUSE_ID"',"referenceNumber":"ASN-SMOKE-2","supplierName":"Acme Supply","lines":[{"itemBarcode":"ITEM-10021","quantityExpected":10000,"quantityReceived":10000}]}')
RECEIPT2_LINE_ID=$(echo "$RECEIPT2_JSON" | python -c "import sys,json;print(json.load(sys.stdin)['lines'][0]['id'])")
curl -s -w "\nHTTP:%{http_code}\n" -X POST "$BASE/api/putaway" -H "Authorization: Bearer $WORKER" -H "Content-Type: application/json" \
  -d '{"itemBarcode":"ITEM-10021","receiptLineId":'"$RECEIPT2_LINE_ID"',"locatorCode":"'"$LOCATOR_CODE"'","subinventoryId":'"$SUB_ID"',"quantity":10000}'

echo
echo "--- 9. Create TWO CONCURRENT pick orders for 20 units each of ITEM-10021 (40 > 30 on hand) ---"
curl -s -X POST "$BASE/api/pick-orders" -H "Authorization: Bearer $WORKER" -H "Content-Type: application/json" \
  -d '{"warehouseId":'"$WAREHOUSE_ID"',"orderType":"SALES","lines":[{"itemBarcode":"ITEM-10021","quantityRequested":20}]}' > pick1.json.tmp &
PID1=$!
curl -s -X POST "$BASE/api/pick-orders" -H "Authorization: Bearer $WORKER" -H "Content-Type: application/json" \
  -d '{"warehouseId":'"$WAREHOUSE_ID"',"orderType":"SALES","lines":[{"itemBarcode":"ITEM-10021","quantityRequested":20}]}' > pick2.json.tmp &
PID2=$!
wait $PID1 $PID2
echo "Pick order 1:"; cat pick1.json.tmp; echo
echo "Pick order 2:"; cat pick2.json.tmp; echo

ALLOC1=$(python -c "import json;print(json.load(open('pick1.json.tmp'))['lines'][0]['quantityAllocated'])")
ALLOC2=$(python -c "import json;print(json.load(open('pick2.json.tmp'))['lines'][0]['quantityAllocated'])")
echo "Allocated: pick1=$ALLOC1 pick2=$ALLOC2 (sum must be <= 30, the on-hand quantity)"
python -c "assert float('$ALLOC1') + float('$ALLOC2') <= 30.0001, 'OVER-ALLOCATION DETECTED'; print('OK: total allocated', float('$ALLOC1') + float('$ALLOC2'), '<= 30 on-hand')"

echo
echo "--- 10. Confirm and ship BOTH pick orders (fully releasing their allocations) ---"
PICK1_ID=$(python -c "import json;print(json.load(open('pick1.json.tmp'))['id'])")
PICK2_ID=$(python -c "import json;print(json.load(open('pick2.json.tmp'))['id'])")
curl -s -X POST "$BASE/api/pick-orders/$PICK1_ID/confirm-pick" -H "Authorization: Bearer $WORKER"
echo
curl -s -X POST "$BASE/api/pick-orders/$PICK1_ID/ship" -H "Authorization: Bearer $WORKER"
echo
curl -s -X POST "$BASE/api/pick-orders/$PICK2_ID/confirm-pick" -H "Authorization: Bearer $WORKER"
echo
curl -s -X POST "$BASE/api/pick-orders/$PICK2_ID/ship" -H "Authorization: Bearer $WORKER"
echo

echo
echo "--- 11. On-hand report after shipping both (expect 0 on-hand, 0 allocated - all 30 shipped) ---"
curl -s "$BASE/api/reports/onhand" -H "Authorization: Bearer $WORKER"
echo

echo
echo "--- 12. Cycle count: create a count for ITEM-10021 @ $LOCATOR_CODE, count a variance, post it ---"
LOCATOR_ID=$(curl -s "$BASE/api/master-data/subinventories/$SUB_ID/locators" -H "Authorization: Bearer $WORKER" | python -c "
import sys,json
locs = json.load(sys.stdin)
match = [l for l in locs if l['code']=='$LOCATOR_CODE'][0]
print(match['id'])
")
CC_JSON=$(curl -s -X POST "$BASE/api/cycle-counts" -H "Authorization: Bearer $MANAGER" -H "Content-Type: application/json" \
  -d '{"warehouseId":'"$WAREHOUSE_ID"',"lines":[{"itemBarcode":"ITEM-10021","locatorId":'"$LOCATOR_ID"'}]}')
echo "$CC_JSON"
CC_ID=$(echo "$CC_JSON" | python -c "import sys,json;print(json.load(sys.stdin)['id'])")
CC_LINE_ID=$(echo "$CC_JSON" | python -c "import sys,json;print(json.load(sys.stdin)['lines'][0]['id'])")
SYSTEM_QTY=$(echo "$CC_JSON" | python -c "import sys,json;print(json.load(sys.stdin)['lines'][0]['systemQuantity'])")
echo "cycle count id=$CC_ID line=$CC_LINE_ID systemQuantity=$SYSTEM_QTY"

COUNTED_QTY="7"
echo "Entering physical count of $COUNTED_QTY (system says $SYSTEM_QTY)"
curl -s -X POST "$BASE/api/cycle-counts/$CC_ID/lines/$CC_LINE_ID/count" -H "Authorization: Bearer $WORKER" -H "Content-Type: application/json" \
  -d '{"countedQuantity":'"$COUNTED_QTY"'}'
echo

echo "Posting the cycle count (RBAC: wworker lacks CYCLECOUNT_POST - expect 403)"
curl -s -w "\nHTTP:%{http_code}\n" -X POST "$BASE/api/cycle-counts/$CC_ID/post" -H "Authorization: Bearer $WORKER"

echo
echo "Posting the cycle count as wmanager (has CYCLECOUNT_POST) - expect success"
curl -s -X POST "$BASE/api/cycle-counts/$CC_ID/post" -H "Authorization: Bearer $MANAGER"
echo

echo
echo "--- 13. Verify on-hand corrected to exactly $COUNTED_QTY and audit trail is queryable ---"
ITEM_ID=$(curl -s "$BASE/api/items/by-barcode/ITEM-10021" -H "Authorization: Bearer $WORKER" | python -c "import sys,json;print(json.load(sys.stdin)['id'])")
curl -s "$BASE/api/reports/onhand" -H "Authorization: Bearer $WORKER"
echo
echo "Inventory transaction history for ITEM-10021 (look for CYCLE_COUNT_ADJUSTMENT with old/new quantity):"
curl -s "$BASE/api/reports/items/$ITEM_ID/transactions" -H "Authorization: Bearer $WORKER"
echo

echo
echo "=================================================================="
echo "SMOKE TEST COMPLETE"
echo "=================================================================="

rm -f pick1.json.tmp pick2.json.tmp
