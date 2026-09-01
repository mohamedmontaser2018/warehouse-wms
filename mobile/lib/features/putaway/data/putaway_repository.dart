import '../../../core/api/api_client.dart';
import '../domain/putaway_models.dart';

class PutAwayRepository {
  final ApiClient apiClient;

  PutAwayRepository({required this.apiClient});

  Future<List<SubinventoryModel>> listSubinventories(int warehouseId) async {
    final response = await apiClient.get('/api/master-data/warehouses/$warehouseId/subinventories') as List;
    return response.map((e) => SubinventoryModel.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<List<LocatorModel>> listLocators(int subinventoryId) async {
    final response = await apiClient.get('/api/master-data/subinventories/$subinventoryId/locators') as List;
    return response.map((e) => LocatorModel.fromJson(e as Map<String, dynamic>)).toList();
  }

  /// POST /api/putaway - the two-scan submit action: item barcode + locator
  /// code, guarded server-side against both over-putaway and locator
  /// capacity. A rejection surfaces as an ApiException (409 CAPACITY_EXCEEDED
  /// or 409 OVER_PUTAWAY) that the screen shows verbatim to the worker.
  Future<PutAwayResultModel> putAway({
    required String itemBarcode,
    required int receiptLineId,
    required String locatorCode,
    required int subinventoryId,
    required String quantity,
  }) async {
    final response = await apiClient.post('/api/putaway', body: {
      'itemBarcode': itemBarcode,
      'receiptLineId': receiptLineId,
      'locatorCode': locatorCode,
      'subinventoryId': subinventoryId,
      'quantity': quantity,
    }) as Map<String, dynamic>;
    return PutAwayResultModel.fromJson(response);
  }
}
