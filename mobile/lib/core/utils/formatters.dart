/// Small formatting helpers shared across feature screens. Quantities travel
/// through the app as Strings (see the domain models' `.toString()`
/// convention) to avoid floating-point precision loss round-tripping the
/// backend's BigDecimal fields - this trims a trailing ".0"/".00" for display
/// without touching the underlying value used for API calls.
String formatQuantity(String raw) {
  final value = double.tryParse(raw);
  if (value == null) return raw;
  if (value == value.roundToDouble()) {
    return value.toStringAsFixed(0);
  }
  final s = value.toStringAsFixed(4);
  return s.replaceFirst(RegExp(r'0+$'), '').replaceFirst(RegExp(r'\.$'), '');
}

String formatDateTime(DateTime dt) {
  String two(int n) => n.toString().padLeft(2, '0');
  return '${dt.year}-${two(dt.month)}-${two(dt.day)} ${two(dt.hour)}:${two(dt.minute)}';
}
