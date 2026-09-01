import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:mobile/core/api/api_client.dart';
import 'package:mobile/core/api/api_exception.dart';
import 'package:mobile/core/api/providers.dart';
import 'package:mobile/core/database/recent_scans_store.dart';
import 'package:mobile/features/scanning/presentation/scan_controller.dart';

import '../support/mock_api.dart';

/// Verifies the scan-result-handling logic exercised by the mobile app's
/// centerpiece screen: given a barcode string, does it make the right API
/// call and end up in the right UI state? This needs no camera or emulator -
/// same verification-without-emulator approach used elsewhere in this
/// portfolio - because ScanController.scan() takes a plain barcode String,
/// completely decoupled from however that string was obtained (camera
/// detection or manual entry both funnel through here).
void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  const validScanResponse = {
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

  test('scanning a known barcode calls GET /api/items/scan/{barcode} and lands on AsyncData with the parsed item', () async {
    final requests = <String>[];
    final client = buildMockHttpClient(
      {'GET /api/items/scan/ITEM-10021': validScanResponse},
      onRequest: requests.add,
    );

    final container = ProviderContainer(overrides: [
      apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
    ]);
    addTearDown(container.dispose);

    await container.read(scanControllerProvider.notifier).scan('ITEM-10021');
    final state = container.read(scanControllerProvider);

    expect(requests, ['GET /api/items/scan/ITEM-10021']);
    expect(state.hasValue, isTrue);
    expect(state.value, isNotNull);
    expect(state.value!.item.barcode, 'ITEM-10021');
    expect(state.value!.item.name, '14-inch Business Laptop');
    expect(state.value!.totalOnHand, '25');
    expect(state.value!.onhandByLocator.single.locatorCode, 'A-01-01');
  });

  test('a barcode with whitespace is trimmed before the API call is made', () async {
    final requests = <String>[];
    final client = buildMockHttpClient(
      {'GET /api/items/scan/ITEM-10021': validScanResponse},
      onRequest: requests.add,
    );
    final container = ProviderContainer(overrides: [
      apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
    ]);
    addTearDown(container.dispose);

    await container.read(scanControllerProvider.notifier).scan('  ITEM-10021  ');

    expect(requests, ['GET /api/items/scan/ITEM-10021']);
  });

  test('an empty scanned value makes no API call at all', () async {
    final requests = <String>[];
    final client = buildMockHttpClient({}, onRequest: requests.add);
    final container = ProviderContainer(overrides: [
      apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
    ]);
    addTearDown(container.dispose);

    await container.read(scanControllerProvider.notifier).scan('   ');

    expect(requests, isEmpty);
    expect(container.read(scanControllerProvider).value, isNull);
  });

  test('scanning a barcode with no matching item surfaces the backend 404 as an ApiException state', () async {
    final client = buildMockHttpClient(
      {
        'GET /api/items/scan/UNKNOWN-BARCODE': {
          'status': 404,
          'code': 'NOT_FOUND',
          'message': 'No item found for barcode: UNKNOWN-BARCODE',
        },
      },
      statusOverrides: {'GET /api/items/scan/UNKNOWN-BARCODE': 404},
    );
    final container = ProviderContainer(overrides: [
      apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
    ]);
    addTearDown(container.dispose);

    await container.read(scanControllerProvider.notifier).scan('UNKNOWN-BARCODE');
    final state = container.read(scanControllerProvider);

    expect(state.hasError, isTrue);
    final error = state.error;
    expect(error, isA<ApiException>());
    expect((error as ApiException).statusCode, 404);
    expect(error.message, contains('UNKNOWN-BARCODE'));
  });

  test('a burst of duplicate detections for the same code (as a live camera emits) triggers only ONE network call', () async {
    final requests = <String>[];
    final client = buildMockHttpClient(
      {'GET /api/items/scan/ITEM-10021': validScanResponse},
      onRequest: requests.add,
    );
    final container = ProviderContainer(overrides: [
      apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
    ]);
    addTearDown(container.dispose);

    final notifier = container.read(scanControllerProvider.notifier);
    // Fire a second detection before the first lookup has resolved - exactly
    // what a live MobileScanner onDetect callback does for consecutive
    // frames of the same physical label.
    final first = notifier.scan('ITEM-10021');
    final second = notifier.scan('ITEM-10021');
    await Future.wait([first, second]);

    expect(requests, hasLength(1));
    expect(container.read(scanControllerProvider).value?.item.barcode, 'ITEM-10021');
  });

  test('reset() clears the result so the same or a different barcode can be scanned again', () async {
    final requests = <String>[];
    final client = buildMockHttpClient(
      {'GET /api/items/scan/ITEM-10021': validScanResponse},
      onRequest: requests.add,
    );
    final container = ProviderContainer(overrides: [
      apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
    ]);
    addTearDown(container.dispose);

    final notifier = container.read(scanControllerProvider.notifier);
    await notifier.scan('ITEM-10021');
    expect(container.read(scanControllerProvider).value, isNotNull);

    notifier.reset();
    expect(container.read(scanControllerProvider).value, isNull);

    await notifier.scan('ITEM-10021');
    expect(requests, hasLength(2), reason: 're-scanning after reset should make a fresh call, not be treated as a duplicate');
  });

  test('a successful scan is recorded to the on-device recent-scans store', () async {
    final client = buildMockHttpClient({'GET /api/items/scan/ITEM-10021': validScanResponse});
    final container = ProviderContainer(overrides: [
      apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
    ]);
    addTearDown(container.dispose);

    await container.read(scanControllerProvider.notifier).scan('ITEM-10021');

    final recent = await RecentScansStore().recent();
    expect(recent, hasLength(1));
    expect(recent.first.barcode, 'ITEM-10021');
    expect(recent.first.itemName, '14-inch Business Laptop');
  });
}
