import 'dart:convert';
import 'package:shared_preferences/shared_preferences.dart';

/// One entry in the on-device recent-scans history: a lightweight local
/// "database" so a worker can see what they scanned earlier today even
/// without a live connection to re-query the server - useful on a warehouse
/// floor where connectivity is not always perfect. Deliberately simple
/// (SharedPreferences-backed JSON list) rather than a full SQLite schema,
/// since the source of truth for on-hand/allocation state is always the
/// backend; this store only remembers *what was scanned*, not inventory
/// state itself.
class ScanHistoryEntry {
  final String barcode;
  final DateTime scannedAt;
  final String? itemName;

  ScanHistoryEntry({required this.barcode, required this.scannedAt, this.itemName});

  Map<String, dynamic> toJson() => {
        'barcode': barcode,
        'scannedAt': scannedAt.toIso8601String(),
        'itemName': itemName,
      };

  factory ScanHistoryEntry.fromJson(Map<String, dynamic> json) => ScanHistoryEntry(
        barcode: json['barcode'] as String,
        scannedAt: DateTime.parse(json['scannedAt'] as String),
        itemName: json['itemName'] as String?,
      );
}

class RecentScansStore {
  static const _key = 'wms_recent_scans';
  static const _maxEntries = 25;

  Future<List<ScanHistoryEntry>> recent() async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getStringList(_key) ?? const [];
    return raw
        .map((s) => ScanHistoryEntry.fromJson(jsonDecode(s) as Map<String, dynamic>))
        .toList();
  }

  Future<void> record(ScanHistoryEntry entry) async {
    final prefs = await SharedPreferences.getInstance();
    final existing = await recent();
    final updated = [entry, ...existing.where((e) => e.barcode != entry.barcode)]
        .take(_maxEntries)
        .map((e) => jsonEncode(e.toJson()))
        .toList();
    await prefs.setStringList(_key, updated);
  }

  Future<void> clear() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_key);
  }
}
