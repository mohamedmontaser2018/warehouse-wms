import '../../../core/api/api_client.dart';
import '../domain/pick_order.dart';

class PickingRepository {
  final ApiClient apiClient;

  PickingRepository({required this.apiClient});

  Future<List<PickOrderModel>> listAll() async {
    final response = await apiClient.get('/api/pick-orders') as List;
    return response.map((e) => PickOrderModel.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<PickOrderModel> getPickOrder(int id) async {
    final response = await apiClient.get('/api/pick-orders/$id') as Map<String, dynamic>;
    return PickOrderModel.fromJson(response);
  }

  /// POST /api/pick-orders - creation auto-allocates each line against
  /// on-hand via the guarded allocation the backend centerpiece implements;
  /// the response already reflects whatever got allocated (full, partial,
  /// or none if nothing was available).
  Future<PickOrderModel> createPickOrder({
    required int warehouseId,
    String orderType = 'SALES',
    required List<PickOrderLineInput> lines,
  }) async {
    final response = await apiClient.post('/api/pick-orders', body: {
      'warehouseId': warehouseId,
      'orderType': orderType,
      'lines': lines.map((l) => l.toJson()).toList(),
    }) as Map<String, dynamic>;
    return PickOrderModel.fromJson(response);
  }

  Future<void> allocateLine(int lineId) {
    return apiClient.post('/api/pick-orders/lines/$lineId/allocate');
  }

  Future<PickOrderModel> confirmPick(int pickOrderId) async {
    final response = await apiClient.post('/api/pick-orders/$pickOrderId/confirm-pick') as Map<String, dynamic>;
    return PickOrderModel.fromJson(response);
  }

  Future<Map<String, dynamic>> ship(int pickOrderId) async {
    return await apiClient.post('/api/pick-orders/$pickOrderId/ship') as Map<String, dynamic>;
  }
}
