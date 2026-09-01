import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'core/routing/auth_gate.dart';
import 'core/theme/app_theme.dart';

void main() {
  runApp(const ProviderScope(child: WarehouseWmsApp()));
}

class WarehouseWmsApp extends StatelessWidget {
  const WarehouseWmsApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Warehouse WMS',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light(),
      home: const AuthGate(),
    );
  }
}
