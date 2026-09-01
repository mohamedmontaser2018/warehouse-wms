import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/auth/permission_guard.dart';
import '../../../core/utils/formatters.dart';
import '../domain/pick_order.dart';
import 'picking_controller.dart';

class PickingScreen extends ConsumerWidget {
  const PickingScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(pickingControllerProvider);

    return Scaffold(
      body: RefreshIndicator(
        onRefresh: () => ref.read(pickingControllerProvider.notifier).refresh(),
        child: state.when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (err, _) => ListView(children: [
            const SizedBox(height: 80),
            Center(child: Text(err is ApiException ? err.message : 'Failed to load pick orders.')),
          ]),
          data: (orders) => orders.isEmpty
              ? ListView(children: const [
                  SizedBox(height: 80),
                  Center(child: Text('No pick orders yet. Tap + to create one.')),
                ])
              : ListView.builder(
                  itemCount: orders.length,
                  itemBuilder: (context, i) => _PickOrderTile(order: orders[i]),
                ),
        ),
      ),
      floatingActionButton: PermissionGuard(
        permission: 'PICK_CREATE',
        child: FloatingActionButton.extended(
          onPressed: () => _showCreateSheet(context),
          icon: const Icon(Icons.add),
          label: const Text('New pick'),
        ),
      ),
    );
  }

  void _showCreateSheet(BuildContext context) {
    showModalBottomSheet(context: context, isScrollControlled: true, builder: (_) => const _CreatePickOrderSheet());
  }
}

class _PickOrderTile extends ConsumerWidget {
  final PickOrderModel order;

  const _PickOrderTile({required this.order});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return ExpansionTile(
      title: Text(order.pickOrderNumber),
      subtitle: Text('${order.orderType} · ${order.pickStatus}'),
      children: [
        ...order.lines.map(
          (line) => ListTile(
            title: Text(line.itemSku),
            subtitle: Text(
              'Requested ${formatQuantity(line.quantityRequested)} · Allocated ${formatQuantity(line.quantityAllocated)}'
              ' · Picked ${formatQuantity(line.quantityPicked)} · ${line.lineStatus}'
              '${line.allocations.isNotEmpty ? '\nFrom: ${line.allocations.map((a) => '${a.locatorCode} (${formatQuantity(a.quantity)})').join(', ')}' : ''}',
            ),
            isThreeLine: line.allocations.isNotEmpty,
          ),
        ),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
          child: Wrap(
            spacing: 8,
            children: [
              if (order.pickStatus == 'ALLOCATED' || order.pickStatus == 'PARTIALLY_ALLOCATED')
                PermissionGuard(
                  permission: 'PICK_EXECUTE',
                  child: FilledButton.tonal(
                    onPressed: () => ref.read(pickingControllerProvider.notifier).confirmPick(order.id),
                    child: const Text('Confirm pick'),
                  ),
                ),
              if (order.pickStatus == 'PICKED')
                PermissionGuard(
                  permission: 'SHIPMENT_CREATE',
                  child: FilledButton(
                    onPressed: () => ref.read(pickingControllerProvider.notifier).ship(order.id),
                    child: const Text('Ship'),
                  ),
                ),
            ],
          ),
        ),
      ],
    );
  }
}

class _CreatePickOrderSheet extends ConsumerStatefulWidget {
  const _CreatePickOrderSheet();

  @override
  ConsumerState<_CreatePickOrderSheet> createState() => _CreatePickOrderSheetState();
}

class _CreatePickOrderSheetState extends ConsumerState<_CreatePickOrderSheet> {
  final _barcodeController = TextEditingController();
  final _qtyController = TextEditingController();
  bool _submitting = false;
  String? _error;

  @override
  void dispose() {
    _barcodeController.dispose();
    _qtyController.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (_barcodeController.text.trim().isEmpty || _qtyController.text.trim().isEmpty) {
      setState(() => _error = 'Enter an item barcode and quantity.');
      return;
    }
    setState(() {
      _submitting = true;
      _error = null;
    });
    try {
      await ref.read(pickingControllerProvider.notifier).createPickOrder([
        PickOrderLineInput(itemBarcode: _barcodeController.text.trim(), quantityRequested: _qtyController.text.trim()),
      ]);
      if (mounted) Navigator.of(context).pop();
    } catch (e) {
      setState(() => _error = e is ApiException ? e.message : 'Failed to create pick order.');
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
            Text('New pick order', style: Theme.of(context).textTheme.titleLarge),
            const SizedBox(height: 12),
            if (_error != null) ...[
              Text(_error!, style: TextStyle(color: Colors.red.shade700)),
              const SizedBox(height: 8),
            ],
            TextField(controller: _barcodeController, decoration: const InputDecoration(labelText: 'Item barcode')),
            const SizedBox(height: 8),
            TextField(
              controller: _qtyController,
              decoration: const InputDecoration(labelText: 'Quantity requested'),
              keyboardType: TextInputType.number,
            ),
            const SizedBox(height: 16),
            FilledButton(
              onPressed: _submitting ? null : _submit,
              child: _submitting ? const CircularProgressIndicator() : const Text('Create (auto-allocates)'),
            ),
          ],
        ),
      ),
    );
  }
}
