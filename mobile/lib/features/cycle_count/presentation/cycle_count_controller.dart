import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../../receiving/presentation/receiving_controller.dart' show warehousesProvider;
import '../data/cycle_count_repository.dart';
import '../domain/cycle_count.dart';

final cycleCountRepositoryProvider = Provider<CycleCountRepository>((ref) {
  return CycleCountRepository(apiClient: ref.watch(apiClientProvider));
});

class CycleCountController extends AsyncNotifier<List<CycleCountModel>> {
  @override
  Future<List<CycleCountModel>> build() {
    return ref.watch(cycleCountRepositoryProvider).listAll();
  }

  Future<void> refresh() async {
    state = const AsyncLoading();
    state = await AsyncValue.guard(() => ref.read(cycleCountRepositoryProvider).listAll());
  }

  Future<CycleCountModel> createCycleCount(List<CycleCountLineInput> lines) async {
    final warehouses = await ref.read(warehousesProvider.future);
    if (warehouses.isEmpty) {
      throw StateError('No warehouse configured');
    }
    final cc = await ref.read(cycleCountRepositoryProvider).createCycleCount(
          warehouseId: warehouses.first.id,
          lines: lines,
        );
    await refresh();
    return cc;
  }

  Future<void> enterCount(int cycleCountId, int lineId, String countedQuantity) async {
    await ref.read(cycleCountRepositoryProvider).enterCount(cycleCountId, lineId, countedQuantity);
    await refresh();
  }

  Future<void> post(int cycleCountId) async {
    await ref.read(cycleCountRepositoryProvider).post(cycleCountId);
    await refresh();
  }
}

final cycleCountControllerProvider = AsyncNotifierProvider<CycleCountController, List<CycleCountModel>>(
  CycleCountController.new,
);
