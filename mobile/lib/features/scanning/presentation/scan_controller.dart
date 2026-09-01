import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../../../core/database/recent_scans_store.dart';
import '../data/scan_repository.dart';
import '../domain/item_scan_result.dart';

final scanRepositoryProvider = Provider<ScanRepository>((ref) {
  return ScanRepository(apiClient: ref.watch(apiClientProvider));
});

final recentScansStoreProvider = Provider<RecentScansStore>((ref) => RecentScansStore());

/// Turns a scanned (or manually typed) barcode string into a real backend
/// lookup and holds the resulting UI state. This is the class the "scan
/// result handling" unit tests exercise directly - given a barcode, verify
/// the correct API call is made and the state ends up correct - independent
/// of whether a camera is available, per the same
/// verification-without-emulator approach used elsewhere in this portfolio.
class ScanController extends AsyncNotifier<ItemScanResult?> {
  String? _lastBarcode;
  bool _busy = false;

  @override
  Future<ItemScanResult?> build() async => null;

  /// True while a lookup triggered by [scan] is in flight - used by the
  /// camera screen to ignore the flood of duplicate detection events a
  /// scanner emits for the same physical barcode within a few frames.
  bool get isBusy => _busy;

  String? get lastBarcode => _lastBarcode;

  Future<void> scan(String rawBarcode) async {
    final barcode = rawBarcode.trim();
    if (barcode.isEmpty) return;
    // A live camera feed fires many detection callbacks per second for the
    // same physical label; without this guard, one scan would trigger a
    // burst of identical network calls.
    if (_busy) return;
    if (barcode == _lastBarcode && state.hasValue) return;

    _busy = true;
    _lastBarcode = barcode;
    state = const AsyncLoading();
    final result = await AsyncValue.guard(() => ref.read(scanRepositoryProvider).scanByBarcode(barcode));
    state = result;

    final scanned = result.valueOrNull;
    if (scanned != null) {
      await ref.read(recentScansStoreProvider).record(
            ScanHistoryEntry(barcode: barcode, scannedAt: DateTime.now(), itemName: scanned.item.name),
          );
    }
    _busy = false;
  }

  /// Clears the current result so the camera screen can scan a different
  /// barcode (including re-scanning the SAME one, e.g. after a put-away
  /// changed its on-hand and the worker wants a fresh read).
  void reset() {
    _lastBarcode = null;
    _busy = false;
    state = const AsyncData(null);
  }
}

final scanControllerProvider = AsyncNotifierProvider<ScanController, ItemScanResult?>(
  ScanController.new,
);
