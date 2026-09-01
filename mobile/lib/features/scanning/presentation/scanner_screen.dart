import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:mobile_scanner/mobile_scanner.dart';
import '../../../core/api/api_exception.dart';
import 'scan_controller.dart';
import 'scan_result_view.dart';

/// The centerpiece screen: point the camera at a barcode (an item label, a
/// receipt line's tag, etc.) and get item + on-hand + locator(s) back in
/// real time via [ScanController.scan]. Falls back to manual entry so the
/// flow still works on a device/emulator without camera access.
class ScannerScreen extends ConsumerStatefulWidget {
  const ScannerScreen({super.key});

  @override
  ConsumerState<ScannerScreen> createState() => _ScannerScreenState();
}

class _ScannerScreenState extends ConsumerState<ScannerScreen> {
  final _manualController = TextEditingController();
  final MobileScannerController _cameraController = MobileScannerController();
  bool _cameraFailed = false;

  @override
  void dispose() {
    _manualController.dispose();
    _cameraController.dispose();
    super.dispose();
  }

  void _onDetect(BarcodeCapture capture) {
    for (final barcode in capture.barcodes) {
      final value = barcode.rawValue;
      if (value != null && value.isNotEmpty) {
        ref.read(scanControllerProvider.notifier).scan(value);
        break;
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final scanState = ref.watch(scanControllerProvider);

    return Column(
      children: [
        SizedBox(
          height: 260,
          child: _cameraFailed
              ? const ColoredBox(
                  color: Colors.black12,
                  child: Center(child: Text('Camera unavailable - use manual entry below.')),
                )
              : MobileScanner(
                  controller: _cameraController,
                  onDetect: _onDetect,
                  errorBuilder: (context, error, child) {
                    // Runs on devices/emulators/CI without camera hardware -
                    // the app degrades to manual entry rather than crashing.
                    WidgetsBinding.instance.addPostFrameCallback((_) {
                      if (mounted) setState(() => _cameraFailed = true);
                    });
                    return const ColoredBox(
                      color: Colors.black12,
                      child: Center(child: Text('Camera unavailable - use manual entry below.')),
                    );
                  },
                ),
        ),
        Padding(
          padding: const EdgeInsets.all(12),
          child: Row(
            children: [
              Expanded(
                child: TextField(
                  controller: _manualController,
                  decoration: const InputDecoration(labelText: 'Or type a barcode (e.g. ITEM-10021)'),
                  onSubmitted: (value) => ref.read(scanControllerProvider.notifier).scan(value),
                ),
              ),
              const SizedBox(width: 8),
              IconButton.filled(
                onPressed: () => ref.read(scanControllerProvider.notifier).scan(_manualController.text),
                icon: const Icon(Icons.search),
              ),
            ],
          ),
        ),
        Expanded(
          child: scanState.when(
            loading: () => const Center(child: CircularProgressIndicator()),
            error: (err, _) => Center(
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Text(
                  err is ApiException ? err.message : 'Scan lookup failed.',
                  style: TextStyle(color: Colors.red.shade700),
                  textAlign: TextAlign.center,
                ),
              ),
            ),
            data: (result) => result == null
                ? const Center(child: Text('Scan or type a barcode to look up an item.'))
                : ScanResultView(result: result),
          ),
        ),
      ],
    );
  }
}
