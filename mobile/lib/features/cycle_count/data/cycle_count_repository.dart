import '../../../core/api/api_client.dart';
import '../domain/cycle_count.dart';

class CycleCountRepository {
  final ApiClient apiClient;

  CycleCountRepository({required this.apiClient});

  Future<List<CycleCountModel>> listAll() async {
    final response = await apiClient.get('/api/cycle-counts') as List;
    return response.map((e) => CycleCountModel.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<CycleCountModel> createCycleCount({
    required int warehouseId,
    required List<CycleCountLineInput> lines,
  }) async {
    final response = await apiClient.post('/api/cycle-counts', body: {
      'warehouseId': warehouseId,
      'lines': lines.map((l) => l.toJson()).toList(),
    }) as Map<String, dynamic>;
    return CycleCountModel.fromJson(response);
  }

  /// Records a physical count for one line. The backend computes and stores
  /// the variance (counted - system) immediately; nothing touches on-hand
  /// until the whole count is posted.
  Future<CycleCountModel> enterCount(int cycleCountId, int lineId, String countedQuantity) async {
    final response = await apiClient.post(
      '/api/cycle-counts/$cycleCountId/lines/$lineId/count',
      body: {'countedQuantity': countedQuantity},
    ) as Map<String, dynamic>;
    return CycleCountModel.fromJson(response);
  }

  /// Posts every counted variance as a real, audited
  /// CYCLE_COUNT_ADJUSTMENT inventory transaction and corrects on-hand to
  /// match exactly what was counted.
  Future<CycleCountModel> post(int cycleCountId) async {
    final response = await apiClient.post('/api/cycle-counts/$cycleCountId/post') as Map<String, dynamic>;
    return CycleCountModel.fromJson(response);
  }
}
