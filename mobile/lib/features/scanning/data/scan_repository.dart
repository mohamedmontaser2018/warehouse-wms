import '../../../core/api/api_client.dart';
import '../domain/item_scan_result.dart';

class ScanRepository {
  final ApiClient apiClient;

  ScanRepository({required this.apiClient});

  /// GET /api/items/scan/{barcode} - the mobile scanner's primary call.
  /// A barcode that doesn't match any item surfaces as an ApiException with
  /// statusCode 404 (com.wms.exception.ResourceNotFoundException), which the
  /// controller/UI turns into a real "item not found" state, not a crash.
  Future<ItemScanResult> scanByBarcode(String barcode) async {
    final response = await apiClient.get('/api/items/scan/$barcode') as Map<String, dynamic>;
    return ItemScanResult.fromJson(response);
  }
}
