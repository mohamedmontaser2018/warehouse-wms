import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/auth/permission_guard.dart';
import '../../../core/utils/formatters.dart';
import '../../putaway/presentation/putaway_screen.dart';
import '../domain/receipt.dart';
import 'receiving_controller.dart';

class ReceivingScreen extends ConsumerWidget {
  const ReceivingScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final receiptsState = ref.watch(receivingControllerProvider);

    return Scaffold(
      body: RefreshIndicator(
        onRefresh: () => ref.read(receivingControllerProvider.notifier).refresh(),
        child: receiptsState.when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (err, _) => ListView(
            children: [
              const SizedBox(height: 80),
              Center(child: Text(err is ApiException ? err.message : 'Failed to load receipts.')),
            ],
          ),
          data: (receipts) => receipts.isEmpty
              ? ListView(
                  children: const [
                    SizedBox(height: 80),
                    Center(child: Text('No receipts yet. Tap + to receive a new ASN.')),
                  ],
                )
              : ListView.builder(
                  itemCount: receipts.length,
                  itemBuilder: (context, index) => _ReceiptTile(receipt: receipts[index]),
                ),
        ),
      ),
      floatingActionButton: PermissionGuard(
        permission: 'RECEIPT_CREATE',
        child: FloatingActionButton.extended(
          onPressed: () => _showCreateReceiptSheet(context, ref),
          icon: const Icon(Icons.add),
          label: const Text('Receive'),
        ),
      ),
    );
  }

  void _showCreateReceiptSheet(BuildContext context, WidgetRef ref) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      builder: (_) => const _CreateReceiptSheet(),
    );
  }
}

class _ReceiptTile extends StatelessWidget {
  final ReceiptModel receipt;

  const _ReceiptTile({required this.receipt});

  @override
  Widget build(BuildContext context) {
    return ExpansionTile(
      title: Text(receipt.receiptNumber),
      subtitle: Text('${receipt.supplierName ?? 'Unknown supplier'} · ${receipt.receiptStatus}'),
      children: receipt.lines
          .map(
            (line) => ListTile(
              title: Text(line.itemSku),
              subtitle: Text(
                'Received ${formatQuantity(line.quantityReceived)} · Put away ${formatQuantity(line.quantityPutAway)} · ${line.lineStatus}',
              ),
              trailing: line.remainingToPutAway > 0
                  ? PermissionGuard(
                      permission: 'PUTAWAY_EXECUTE',
                      child: FilledButton.tonal(
                        onPressed: () => Navigator.of(context).push(
                          MaterialPageRoute(
                            builder: (_) => PutAwayScreen(
                              receiptLineId: line.id,
                              itemBarcode: line.itemBarcode,
                              itemSku: line.itemSku,
                              remainingQuantity: line.remainingToPutAway,
                            ),
                          ),
                        ),
                        child: const Text('Put away'),
                      ),
                    )
                  : const Icon(Icons.check_circle, color: Colors.green),
            ),
          )
          .toList(),
    );
  }
}

class _CreateReceiptSheet extends ConsumerStatefulWidget {
  const _CreateReceiptSheet();

  @override
  ConsumerState<_CreateReceiptSheet> createState() => _CreateReceiptSheetState();
}

class _CreateReceiptSheetState extends ConsumerState<_CreateReceiptSheet> {
  final _referenceController = TextEditingController();
  final _supplierController = TextEditingController();
  final List<_LineDraft> _lines = [_LineDraft()];
  bool _submitting = false;
  String? _error;

  @override
  void dispose() {
    _referenceController.dispose();
    _supplierController.dispose();
    for (final line in _lines) {
      line.dispose();
    }
    super.dispose();
  }

  Future<void> _submit() async {
    final inputs = _lines
        .where((l) => l.barcodeController.text.trim().isNotEmpty && l.qtyController.text.trim().isNotEmpty)
        .map((l) => ReceiptLineInput(
              itemBarcode: l.barcodeController.text.trim(),
              quantityReceived: l.qtyController.text.trim(),
            ))
        .toList();
    if (inputs.isEmpty) {
      setState(() => _error = 'Add at least one line (barcode + quantity).');
      return;
    }
    setState(() {
      _submitting = true;
      _error = null;
    });
    try {
      await ref.read(receivingControllerProvider.notifier).createReceipt(
            referenceNumber: _referenceController.text.trim().isEmpty ? null : _referenceController.text.trim(),
            supplierName: _supplierController.text.trim().isEmpty ? null : _supplierController.text.trim(),
            lines: inputs,
          );
      if (mounted) Navigator.of(context).pop();
    } catch (e) {
      setState(() => _error = e is ApiException ? e.message : 'Failed to create receipt.');
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: EdgeInsets.only(bottom: MediaQuery.of(context).viewInsets.bottom),
      child: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          mainAxisSize: MainAxisSize.min,
          children: [
            Text('Receive new ASN', style: Theme.of(context).textTheme.titleLarge),
            const SizedBox(height: 12),
            if (_error != null) ...[
              Text(_error!, style: TextStyle(color: Colors.red.shade700)),
              const SizedBox(height: 8),
            ],
            TextField(controller: _referenceController, decoration: const InputDecoration(labelText: 'Reference / ASN #')),
            const SizedBox(height: 8),
            TextField(controller: _supplierController, decoration: const InputDecoration(labelText: 'Supplier name')),
            const SizedBox(height: 16),
            Text('Lines', style: Theme.of(context).textTheme.titleMedium),
            ..._lines.map((line) => _LineRow(
                  draft: line,
                  onRemove: _lines.length > 1 ? () => setState(() => _lines.remove(line)) : null,
                )),
            TextButton.icon(
              onPressed: () => setState(() => _lines.add(_LineDraft())),
              icon: const Icon(Icons.add),
              label: const Text('Add line'),
            ),
            const SizedBox(height: 12),
            FilledButton(
              onPressed: _submitting ? null : _submit,
              child: _submitting ? const CircularProgressIndicator() : const Text('Post receipt'),
            ),
          ],
        ),
      ),
    );
  }
}

class _LineDraft {
  final barcodeController = TextEditingController();
  final qtyController = TextEditingController();

  void dispose() {
    barcodeController.dispose();
    qtyController.dispose();
  }
}

class _LineRow extends StatelessWidget {
  final _LineDraft draft;
  final VoidCallback? onRemove;

  const _LineRow({required this.draft, this.onRemove});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        children: [
          Expanded(
            flex: 2,
            child: TextField(
              controller: draft.barcodeController,
              decoration: const InputDecoration(labelText: 'Item barcode'),
            ),
          ),
          const SizedBox(width: 8),
          Expanded(
            child: TextField(
              controller: draft.qtyController,
              decoration: const InputDecoration(labelText: 'Qty'),
              keyboardType: TextInputType.number,
            ),
          ),
          if (onRemove != null) IconButton(onPressed: onRemove, icon: const Icon(Icons.remove_circle_outline)),
        ],
      ),
    );
  }
}
