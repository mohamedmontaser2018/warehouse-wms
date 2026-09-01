import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../data/putaway_repository.dart';
import '../domain/putaway_models.dart';

final putAwayRepositoryProvider = Provider<PutAwayRepository>((ref) {
  return PutAwayRepository(apiClient: ref.watch(apiClientProvider));
});

final subinventoriesForWarehouseProvider =
    FutureProvider.family<List<SubinventoryModel>, int>((ref, warehouseId) {
  return ref.watch(putAwayRepositoryProvider).listSubinventories(warehouseId);
});

final locatorsForSubinventoryProvider =
    FutureProvider.family<List<LocatorModel>, int>((ref, subinventoryId) {
  return ref.watch(putAwayRepositoryProvider).listLocators(subinventoryId);
});

/// Drives the scan-driven put-away submit action and holds the result of
/// the guarded backend call (capacity check + atomic on-hand upsert).
class PutAwayController extends AsyncNotifier<PutAwayResultModel?> {
  @override
  Future<PutAwayResultModel?> build() async => null;

  Future<void> submit({
    required String itemBarcode,
    required int receiptLineId,
    required String locatorCode,
    required int subinventoryId,
    required String quantity,
  }) async {
    state = const AsyncLoading();
    state = await AsyncValue.guard(() => ref.read(putAwayRepositoryProvider).putAway(
          itemBarcode: itemBarcode,
          receiptLineId: receiptLineId,
          locatorCode: locatorCode,
          subinventoryId: subinventoryId,
          quantity: quantity,
        ));
  }

  void reset() => state = const AsyncData(null);
}

final putAwayControllerProvider = AsyncNotifierProvider<PutAwayController, PutAwayResultModel?>(
  PutAwayController.new,
);
