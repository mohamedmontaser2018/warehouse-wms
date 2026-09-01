import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../../receiving/presentation/receiving_controller.dart' show warehousesProvider;
import '../data/picking_repository.dart';
import '../domain/pick_order.dart';

final pickingRepositoryProvider = Provider<PickingRepository>((ref) {
  return PickingRepository(apiClient: ref.watch(apiClientProvider));
});

class PickingController extends AsyncNotifier<List<PickOrderModel>> {
  @override
  Future<List<PickOrderModel>> build() {
    return ref.watch(pickingRepositoryProvider).listAll();
  }

  Future<void> refresh() async {
    state = const AsyncLoading();
    state = await AsyncValue.guard(() => ref.read(pickingRepositoryProvider).listAll());
  }

  Future<PickOrderModel> createPickOrder(List<PickOrderLineInput> lines) async {
    final warehouses = await ref.read(warehousesProvider.future);
    if (warehouses.isEmpty) {
      throw StateError('No warehouse configured');
    }
    final order = await ref.read(pickingRepositoryProvider).createPickOrder(
          warehouseId: warehouses.first.id,
          lines: lines,
        );
    await refresh();
    return order;
  }

  Future<PickOrderModel> confirmPick(int pickOrderId) async {
    final order = await ref.read(pickingRepositoryProvider).confirmPick(pickOrderId);
    await refresh();
    return order;
  }

  Future<void> ship(int pickOrderId) async {
    await ref.read(pickingRepositoryProvider).ship(pickOrderId);
    await refresh();
  }

  Future<void> allocateLine(int lineId, int pickOrderId) async {
    await ref.read(pickingRepositoryProvider).allocateLine(lineId);
    await refresh();
  }
}

final pickingControllerProvider = AsyncNotifierProvider<PickingController, List<PickOrderModel>>(
  PickingController.new,
);
