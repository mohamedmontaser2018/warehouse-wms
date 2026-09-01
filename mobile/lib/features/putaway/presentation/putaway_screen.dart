import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/utils/formatters.dart';
import '../../receiving/presentation/receiving_controller.dart';
import '../domain/putaway_models.dart';
import 'putaway_controller.dart';

/// Scan-driven put-away: the item is already known (it came from a receipt
/// line), so the worker just scans/enters the destination locator's code
/// and confirms a quantity. Submitting calls the guarded backend endpoint
/// that atomically checks locator capacity and upserts on-hand.
class PutAwayScreen extends ConsumerStatefulWidget {
  final int receiptLineId;
  final String itemBarcode;
  final String itemSku;
  final double remainingQuantity;

  const PutAwayScreen({
    super.key,
    required this.receiptLineId,
    required this.itemBarcode,
    required this.itemSku,
    required this.remainingQuantity,
  });

  @override
  ConsumerState<PutAwayScreen> createState() => _PutAwayScreenState();
}

class _PutAwayScreenState extends ConsumerState<PutAwayScreen> {
  final _locatorCodeController = TextEditingController();
  late final TextEditingController _qtyController =
      TextEditingController(text: formatQuantity(widget.remainingQuantity.toString()));
  int? _subinventoryId;

  @override
  void dispose() {
    _locatorCodeController.dispose();
    _qtyController.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final subinventoryId = _subinventoryId;
    final locatorCode = _locatorCodeController.text.trim();
    final quantity = _qtyController.text.trim();
    if (subinventoryId == null || locatorCode.isEmpty || quantity.isEmpty) return;

    await ref.read(putAwayControllerProvider.notifier).submit(
          itemBarcode: widget.itemBarcode,
          receiptLineId: widget.receiptLineId,
          locatorCode: locatorCode,
          subinventoryId: subinventoryId,
          quantity: quantity,
        );
  }

  @override
  Widget build(BuildContext context) {
    final warehousesAsync = ref.watch(warehousesProvider);
    final putAwayState = ref.watch(putAwayControllerProvider);

    ref.listen(putAwayControllerProvider, (previous, next) {
      if (next.hasValue && next.value != null && !(previous?.hasValue == true && previous?.value != null)) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Put away ${formatQuantity(next.value!.quantityPutAway)} to ${next.value!.locatorCode}')),
        );
        Navigator.of(context).pop();
      }
    });

    return Scaffold(
      appBar: AppBar(title: Text('Put away ${widget.itemSku}')),
      body: warehousesAsync.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (err, _) => Center(child: Text('Failed to load warehouses.')),
        data: (warehouses) {
          if (warehouses.isEmpty) return const Center(child: Text('No warehouse configured.'));
          final warehouseId = warehouses.first.id;
          final subinventoriesAsync = ref.watch(subinventoriesForWarehouseProvider(warehouseId));

          return Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text('Remaining to put away: ${formatQuantity(widget.remainingQuantity.toString())}'),
                const SizedBox(height: 16),
                subinventoriesAsync.when(
                  loading: () => const LinearProgressIndicator(),
                  error: (_, __) => const Text('Failed to load subinventories.'),
                  data: (subs) => DropdownButtonFormField<int>(
                    value: _subinventoryId,
                    decoration: const InputDecoration(labelText: 'Subinventory'),
                    items: subs.map((s) => DropdownMenuItem(value: s.id, child: Text('${s.code} · ${s.name}'))).toList(),
                    onChanged: (value) => setState(() => _subinventoryId = value),
                  ),
                ),
                const SizedBox(height: 12),
                if (_subinventoryId != null) _LocatorPicker(subinventoryId: _subinventoryId!, controller: _locatorCodeController),
                const SizedBox(height: 12),
                TextField(
                  controller: _locatorCodeController,
                  decoration: const InputDecoration(labelText: 'Locator code (scan or pick above)'),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller: _qtyController,
                  decoration: const InputDecoration(labelText: 'Quantity'),
                  keyboardType: TextInputType.number,
                ),
                const SizedBox(height: 20),
                if (putAwayState.hasError)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 12),
                    child: Text(
                      putAwayState.error is ApiException ? (putAwayState.error as ApiException).message : 'Put-away failed.',
                      style: TextStyle(color: Colors.red.shade700),
                    ),
                  ),
                FilledButton(
                  onPressed: putAwayState.isLoading ? null : _submit,
                  child: putAwayState.isLoading ? const CircularProgressIndicator() : const Text('Confirm put-away'),
                ),
              ],
            ),
          );
        },
      ),
    );
  }
}

class _LocatorPicker extends ConsumerWidget {
  final int subinventoryId;
  final TextEditingController controller;

  const _LocatorPicker({required this.subinventoryId, required this.controller});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final locatorsAsync = ref.watch(locatorsForSubinventoryProvider(subinventoryId));
    return locatorsAsync.when(
      loading: () => const LinearProgressIndicator(),
      error: (_, __) => const SizedBox.shrink(),
      data: (locators) => Wrap(
        spacing: 8,
        children: locators
            .map((LocatorModel l) => ActionChip(
                  label: Text(l.code),
                  onPressed: () => controller.text = l.code,
                ))
            .toList(),
      ),
    );
  }
}
