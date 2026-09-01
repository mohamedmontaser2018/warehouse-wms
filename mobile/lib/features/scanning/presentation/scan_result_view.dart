import 'package:flutter/material.dart';
import '../../../core/utils/formatters.dart';
import '../domain/item_scan_result.dart';

/// Renders a fetched [ItemScanResult]: item details + on-hand + locator(s) -
/// the payload the whole scanning feature exists to show. Split out from
/// the camera screen so it can be reused (e.g. shown inline after a manual
/// barcode search) and unit-tested without a camera.
class ScanResultView extends StatelessWidget {
  final ItemScanResult result;

  const ScanResultView({super.key, required this.result});

  @override
  Widget build(BuildContext context) {
    final item = result.item;
    return SingleChildScrollView(
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(item.name, style: Theme.of(context).textTheme.headlineSmall),
          const SizedBox(height: 4),
          Text('SKU ${item.sku} · Barcode ${item.barcode}', style: Theme.of(context).textTheme.bodySmall),
          if (item.description != null) ...[
            const SizedBox(height: 8),
            Text(item.description!),
          ],
          const SizedBox(height: 16),
          Row(
            children: [
              _StatCard(label: 'Total on hand', value: formatQuantity(result.totalOnHand)),
              const SizedBox(width: 12),
              _StatCard(label: 'Available', value: formatQuantity(result.totalAvailable)),
            ],
          ),
          const SizedBox(height: 20),
          Text('By locator', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          if (result.onhandByLocator.isEmpty)
            const Padding(
              padding: EdgeInsets.symmetric(vertical: 8),
              child: Text('No on-hand recorded anywhere yet.'),
            )
          else
            ...result.onhandByLocator.map(
              (loc) => Card(
                child: ListTile(
                  leading: const Icon(Icons.location_on_outlined),
                  title: Text('${loc.subinventoryCode} / ${loc.locatorCode}'),
                  subtitle: Text('Qty ${formatQuantity(loc.quantity)} · Allocated ${formatQuantity(loc.allocatedQuantity)}'),
                  trailing: Text(
                    formatQuantity(loc.availableQuantity),
                    style: const TextStyle(fontWeight: FontWeight.bold),
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _StatCard extends StatelessWidget {
  final String label;
  final String value;

  const _StatCard({required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    return Expanded(
      child: Card(
        child: Padding(
          padding: const EdgeInsets.all(12),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(label, style: Theme.of(context).textTheme.bodySmall),
              const SizedBox(height: 4),
              Text(value, style: Theme.of(context).textTheme.headlineMedium),
            ],
          ),
        ),
      ),
    );
  }
}
