import 'package:flutter_test/flutter_test.dart';
import 'package:mobile/features/cycle_count/domain/cycle_count.dart';
import 'package:mobile/features/picking/domain/pick_order.dart';
import 'package:mobile/features/putaway/domain/putaway_models.dart';
import 'package:mobile/features/receiving/domain/receipt.dart';
import 'package:mobile/features/scanning/domain/item_scan_result.dart';

void main() {
  group('ItemScanResult.fromJson', () {
    test('parses item + on-hand + locators from the scan endpoint payload', () {
      final json = {
        'item': {
          'id': 1,
          'sku': 'SKU-10021',
          'barcode': 'ITEM-10021',
          'name': '14-inch Business Laptop',
          'description': 'Business-class laptop',
          'uom': 'EA',
          'category': 'ELECTRONICS',
          'lotControlled': false,
          'serialControlled': false,
        },
        'totalOnHand': 25,
        'totalAvailable': 15,
        'onhandByLocator': [
          {
            'id': 1,
            'itemId': 1,
            'itemSku': 'SKU-10021',
            'itemBarcode': 'ITEM-10021',
            'locatorId': 5,
            'locatorCode': 'A-01-01',
            'subinventoryCode': 'GENERAL',
            'quantity': 25,
            'allocatedQuantity': 10,
            'availableQuantity': 15,
          }
        ],
      };

      final result = ItemScanResult.fromJson(json);

      expect(result.item.barcode, 'ITEM-10021');
      expect(result.item.name, '14-inch Business Laptop');
      expect(result.totalOnHand, '25');
      expect(result.totalAvailable, '15');
      expect(result.onhandByLocator, hasLength(1));
      expect(result.onhandByLocator.first.locatorCode, 'A-01-01');
      expect(result.onhandByLocator.first.availableQuantity, '15');
    });
  });

  group('ReceiptLineModel', () {
    test('remainingToPutAway reflects received minus already put away', () {
      final line = ReceiptLineModel.fromJson({
        'id': 1,
        'itemId': 1,
        'itemSku': 'SKU-10021',
        'itemBarcode': 'ITEM-10021',
        'quantityExpected': 10,
        'quantityReceived': 10,
        'quantityPutAway': 4,
        'lineStatus': 'PARTIALLY_PUT_AWAY',
      });

      expect(line.remainingToPutAway, 6);
    });
  });

  group('PutAwayResultModel.fromJson', () {
    test('parses the guarded put-away response', () {
      final result = PutAwayResultModel.fromJson({
        'itemId': 1,
        'itemSku': 'SKU-10021',
        'locatorId': 5,
        'locatorCode': 'A-01-03',
        'quantityPutAway': 6,
        'onhandQuantity': 6,
        'locatorCurrentQuantity': 6,
        'locatorMaxCapacity': 10,
      });

      expect(result.locatorCode, 'A-01-03');
      expect(result.onhandQuantity, '6');
      expect(result.locatorMaxCapacity, '10');
    });
  });

  group('PickOrderLineModel', () {
    test('parses allocations reflecting a split across locators', () {
      final line = PickOrderLineModel.fromJson({
        'id': 1,
        'itemId': 1,
        'itemSku': 'SKU-10021',
        'itemBarcode': 'ITEM-10021',
        'quantityRequested': 10,
        'quantityAllocated': 10,
        'quantityPicked': 0,
        'lineStatus': 'ALLOCATED',
        'allocations': [
          {'locatorId': 5, 'locatorCode': 'A-01-01', 'quantity': 6},
          {'locatorId': 6, 'locatorCode': 'A-01-02', 'quantity': 4},
        ],
      });

      expect(line.allocations, hasLength(2));
      expect(line.allocations.first.locatorCode, 'A-01-01');
      expect(line.allocations.first.quantity, '6');
      expect(line.allocations.last.quantity, '4');
    });
  });

  group('CycleCountLineModel', () {
    test('parses a posted variance line', () {
      final line = CycleCountLineModel.fromJson({
        'id': 1,
        'itemId': 1,
        'itemSku': 'SKU-10021',
        'locatorId': 5,
        'locatorCode': 'A-01-01',
        'systemQuantity': 15,
        'countedQuantity': 12,
        'variance': -3,
        'lineStatus': 'POSTED',
      });

      expect(line.systemQuantity, '15');
      expect(line.countedQuantity, '12');
      expect(line.variance, '-3');
      expect(line.lineStatus, 'POSTED');
    });
  });
}
