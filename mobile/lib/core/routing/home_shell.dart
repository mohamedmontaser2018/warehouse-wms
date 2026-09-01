import 'package:flutter/material.dart';
import '../../features/cycle_count/presentation/cycle_count_screen.dart';
import '../../features/picking/presentation/picking_screen.dart';
import '../../features/profile/presentation/profile_screen.dart';
import '../../features/receiving/presentation/receiving_screen.dart';
import '../../features/scanning/presentation/scanner_screen.dart';

/// Bottom-nav shell for the signed-in app. "Scan" is first and default -
/// it's the centerpiece of this app's UX (barcode -> item + on-hand +
/// locator). Put-away is reached from a receipt line (Receiving tab) since
/// it always needs a specific receipt line to guard against over-putaway.
class HomeShell extends StatefulWidget {
  const HomeShell({super.key});

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> {
  int _index = 0;

  static const _titles = ['Scan', 'Receiving', 'Picking', 'Cycle Counts', 'Profile'];

  static const _screens = [
    ScannerScreen(),
    ReceivingScreen(),
    PickingScreen(),
    CycleCountScreen(),
    ProfileScreen(),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(_titles[_index])),
      body: IndexedStack(index: _index, children: _screens),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _index,
        onDestinationSelected: (i) => setState(() => _index = i),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.qr_code_scanner), label: 'Scan'),
          NavigationDestination(icon: Icon(Icons.move_to_inbox_outlined), label: 'Receiving'),
          NavigationDestination(icon: Icon(Icons.shopping_cart_checkout), label: 'Picking'),
          NavigationDestination(icon: Icon(Icons.fact_check_outlined), label: 'Counts'),
          NavigationDestination(icon: Icon(Icons.person_outline), label: 'Profile'),
        ],
      ),
    );
  }
}
