import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../data/receiving_repository.dart';
import '../domain/receipt.dart';

final receivingRepositoryProvider = Provider<ReceivingRepository>((ref) {
  return ReceivingRepository(apiClient: ref.watch(apiClientProvider));
});

final warehousesProvider = FutureProvider<List<Warehouse>>((ref) {
  return ref.watch(receivingRepositoryProvider).listWarehouses();
});

class ReceivingController extends AsyncNotifier<List<ReceiptModel>> {
  int? _warehouseId;

  @override
  Future<List<ReceiptModel>> build() async {
    final warehouses = await ref.watch(warehousesProvider.future);
    if (warehouses.isEmpty) return [];
    _warehouseId = warehouses.first.id;
    return ref.watch(receivingRepositoryProvider).listByWarehouse(_warehouseId!);
  }

  Future<void> refresh() async {
    if (_warehouseId == null) return;
    state = const AsyncLoading();
    state = await AsyncValue.guard(() => ref.read(receivingRepositoryProvider).listByWarehouse(_warehouseId!));
  }

  Future<ReceiptModel> createReceipt({
    String? referenceNumber,
    String? supplierName,
    required List<ReceiptLineInput> lines,
  }) async {
    final warehouseId = _warehouseId;
    if (warehouseId == null) {
      throw StateError('No warehouse loaded yet');
    }
    final receipt = await ref.read(receivingRepositoryProvider).createReceipt(
          warehouseId: warehouseId,
          referenceNumber: referenceNumber,
          supplierName: supplierName,
          lines: lines,
        );
    await refresh();
    return receipt;
  }
}

final receivingControllerProvider = AsyncNotifierProvider<ReceivingController, List<ReceiptModel>>(
  ReceivingController.new,
);
