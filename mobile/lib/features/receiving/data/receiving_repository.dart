import '../../../core/api/api_client.dart';
import '../domain/receipt.dart';

class ReceivingRepository {
  final ApiClient apiClient;

  ReceivingRepository({required this.apiClient});

  Future<List<Warehouse>> listWarehouses() async {
    final response = await apiClient.get('/api/master-data/warehouses') as List;
    return response.map((e) => Warehouse.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<List<ReceiptModel>> listByWarehouse(int warehouseId) async {
    final response = await apiClient.get('/api/receipts?warehouseId=$warehouseId') as List;
    return response.map((e) => ReceiptModel.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<ReceiptModel> getReceipt(int id) async {
    final response = await apiClient.get('/api/receipts/$id') as Map<String, dynamic>;
    return ReceiptModel.fromJson(response);
  }

  /// POST /api/receipts - the ASN/receiving document. Each line is matched
  /// to an item by scanned barcode; the backend records quantity_received
  /// per line, ready for scan-based put-away.
  Future<ReceiptModel> createReceipt({
    required int warehouseId,
    String? referenceNumber,
    String? supplierName,
    required List<ReceiptLineInput> lines,
  }) async {
    final response = await apiClient.post('/api/receipts', body: {
      'warehouseId': warehouseId,
      if (referenceNumber != null) 'referenceNumber': referenceNumber,
      if (supplierName != null) 'supplierName': supplierName,
      'lines': lines.map((l) => l.toJson()).toList(),
    }) as Map<String, dynamic>;
    return ReceiptModel.fromJson(response);
  }
}
