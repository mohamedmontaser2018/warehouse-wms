import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/auth/permission_guard.dart';
import '../../../core/utils/formatters.dart';
import '../../putaway/presentation/putaway_controller.dart' show subinventoriesForWarehouseProvider, locatorsForSubinventoryProvider;
import '../../receiving/presentation/receiving_controller.dart' show warehousesProvider;
import '../domain/cycle_count.dart';
import 'cycle_count_controller.dart';

class CycleCountScreen extends ConsumerWidget {
  const CycleCountScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(cycleCountControllerProvider);

    return Scaffold(
      body: RefreshIndicator(
        onRefresh: () => ref.read(cycleCountControllerProvider.notifier).refresh(),
        child: state.when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (err, _) => ListView(children: [
            const SizedBox(height: 80),
            Center(child: Text(err is ApiException ? err.message : 'Failed to load cycle counts.')),
          ]),
          data: (counts) => counts.isEmpty
              ? ListView(children: const [
                  SizedBox(height: 80),
                  Center(child: Text('No cycle counts yet. Tap + to start one.')),
                ])
              : ListView.builder(
                  itemCount: counts.length,
                  itemBuilder: (context, i) => _CycleCountTile(count: counts[i]),
                ),
        ),
      ),
      floatingActionButton: PermissionGuard(
        permission: 'CYCLECOUNT_CREATE',
        child: FloatingActionButton.extended(
          onPressed: () => showModalBottomSheet(
            context: context,
            isScrollControlled: true,
            builder: (_) => const _CreateCycleCountSheet(),
          ),
          icon: const Icon(Icons.add),
          label: const Text('New count'),
        ),
      ),
    );
  }
}

class _CycleCountTile extends ConsumerWidget {
  final CycleCountModel count;

  const _CycleCountTile({required this.count});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final allCounted = count.lines.every((l) => l.countedQuantity != null);
    return ExpansionTile(
      title: Text(count.cycleCountNumber),
      subtitle: Text(count.countStatus),
      children: [
        ...count.lines.map((line) => _CycleCountLineTile(cycleCountId: count.id, line: line)),
        if (count.countStatus == 'COUNTED' && allCounted)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
            child: PermissionGuard(
              permission: 'CYCLECOUNT_POST',
              child: FilledButton(
                onPressed: () => ref.read(cycleCountControllerProvider.notifier).post(count.id),
                child: const Text('Post variances'),
              ),
            ),
          ),
      ],
    );
  }
}

class _CycleCountLineTile extends ConsumerStatefulWidget {
  final int cycleCountId;
  final CycleCountLineModel line;

  const _CycleCountLineTile({required this.cycleCountId, required this.line});

  @override
  ConsumerState<_CycleCountLineTile> createState() => _CycleCountLineTileState();
}

class _CycleCountLineTileState extends ConsumerState<_CycleCountLineTile> {
  late final _controller = TextEditingController(text: widget.line.countedQuantity ?? '');

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final line = widget.line;
    return ListTile(
      title: Text('${line.itemSku} @ ${line.locatorCode}'),
      subtitle: Text(
        'System qty ${formatQuantity(line.systemQuantity)}'
        '${line.variance != null ? ' · Variance ${formatQuantity(line.variance!)}' : ''} · ${line.lineStatus}',
      ),
      trailing: SizedBox(
        width: 140,
        child: Row(
          children: [
            Expanded(
              child: TextField(
                controller: _controller,
                enabled: line.lineStatus == 'PENDING',
                decoration: const InputDecoration(labelText: 'Counted'),
                keyboardType: TextInputType.number,
              ),
            ),
            IconButton(
              icon: const Icon(Icons.check),
              onPressed: line.lineStatus != 'PENDING' || _controller.text.trim().isEmpty
                  ? null
                  : () => ref
                      .read(cycleCountControllerProvider.notifier)
                      .enterCount(widget.cycleCountId, line.id, _controller.text.trim()),
            ),
          ],
        ),
      ),
    );
  }
}

class _CreateCycleCountSheet extends ConsumerStatefulWidget {
  const _CreateCycleCountSheet();

  @override
  ConsumerState<_CreateCycleCountSheet> createState() => _CreateCycleCountSheetState();
}

class _CreateCycleCountSheetState extends ConsumerState<_CreateCycleCountSheet> {
  final _barcodeController = TextEditingController();
  int? _subinventoryId;
  int? _locatorId;
  bool _submitting = false;
  String? _error;

  @override
  void dispose() {
    _barcodeController.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (_barcodeController.text.trim().isEmpty || _locatorId == null) {
      setState(() => _error = 'Enter an item barcode and pick a locator.');
      return;
    }
    setState(() {
      _submitting = true;
      _error = null;
    });
    try {
      await ref.read(cycleCountControllerProvider.notifier).createCycleCount([
        CycleCountLineInput(itemBarcode: _barcodeController.text.trim(), locatorId: _locatorId!),
      ]);
      if (mounted) Navigator.of(context).pop();
    } catch (e) {
      setState(() => _error = e is ApiException ? e.message : 'Failed to create cycle count.');
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final warehousesAsync = ref.watch(warehousesProvider);
    return Padding(
      padding: EdgeInsets.only(bottom: MediaQuery.of(context).viewInsets.bottom),
      child: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          mainAxisSize: MainAxisSize.min,
          children: [
            Text('New cycle count', style: Theme.of(context).textTheme.titleLarge),
            const SizedBox(height: 12),
            if (_error != null) ...[
              Text(_error!, style: TextStyle(color: Colors.red.shade700)),
              const SizedBox(height: 8),
            ],
            TextField(controller: _barcodeController, decoration: const InputDecoration(labelText: 'Item barcode')),
            const SizedBox(height: 12),
            warehousesAsync.when(
              loading: () => const LinearProgressIndicator(),
              error: (_, __) => const Text('Failed to load warehouses.'),
              data: (warehouses) {
                if (warehouses.isEmpty) return const Text('No warehouse configured.');
                final subinventoriesAsync = ref.watch(subinventoriesForWarehouseProvider(warehouses.first.id));
                return subinventoriesAsync.when(
                  loading: () => const LinearProgressIndicator(),
                  error: (_, __) => const Text('Failed to load subinventories.'),
                  data: (subs) => DropdownButtonFormField<int>(
                    value: _subinventoryId,
                    decoration: const InputDecoration(labelText: 'Subinventory'),
                    items: subs.map((s) => DropdownMenuItem(value: s.id, child: Text(s.code))).toList(),
                    onChanged: (v) => setState(() {
                      _subinventoryId = v;
                      _locatorId = null;
                    }),
                  ),
                );
              },
            ),
            const SizedBox(height: 12),
            if (_subinventoryId != null)
              Consumer(
                builder: (context, ref, _) {
                  final locatorsAsync = ref.watch(locatorsForSubinventoryProvider(_subinventoryId!));
                  return locatorsAsync.when(
                    loading: () => const LinearProgressIndicator(),
                    error: (_, __) => const Text('Failed to load locators.'),
                    data: (locators) => Wrap(
                      spacing: 8,
                      children: locators
                          .map((l) => ChoiceChip(
                                label: Text(l.code),
                                selected: _locatorId == l.id,
                                onSelected: (_) => setState(() => _locatorId = l.id),
                              ))
                          .toList(),
                    ),
                  );
                },
              ),
            const SizedBox(height: 16),
            FilledButton(
              onPressed: _submitting ? null : _submit,
              child: _submitting ? const CircularProgressIndicator() : const Text('Create count'),
            ),
          ],
        ),
      ),
    );
  }
}
