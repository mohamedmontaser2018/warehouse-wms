import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:mobile/core/api/api_client.dart';
import 'package:mobile/core/api/providers.dart';
import 'package:mobile/core/routing/auth_gate.dart';

import '../support/mock_api.dart';

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  testWidgets('shows the login form when signed out', (tester) async {
    final client = buildMockHttpClient({});

    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
        ],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Warehouse WMS'), findsOneWidget);
    expect(find.widgetWithText(TextField, 'Username'), findsOneWidget);
    expect(find.widgetWithText(TextField, 'Password'), findsOneWidget);
    expect(find.widgetWithText(FilledButton, 'Sign in'), findsOneWidget);
  });

  testWidgets('shows the backend error message on failed login', (tester) async {
    final client = buildMockHttpClient(
      {
        'POST /api/auth/login': {
          'status': 401,
          'code': 'BAD_CREDENTIALS',
          'message': 'Invalid username or password.',
        },
      },
      statusOverrides: {'POST /api/auth/login': 401},
    );

    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
        ],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.enterText(find.widgetWithText(TextField, 'Username'), 'wworker');
    await tester.enterText(find.widgetWithText(TextField, 'Password'), 'wrong-password');
    await tester.tap(find.widgetWithText(FilledButton, 'Sign in'));
    await tester.pumpAndSettle();

    expect(find.text('Invalid username or password.'), findsOneWidget);
  });

  testWidgets('navigates to the home shell with all five feature tabs after a successful login', (tester) async {
    final client = buildMockHttpClient({
      'POST /api/auth/login': {
        'accessToken': 'fake-access-token',
        'refreshToken': 'fake-refresh-token',
        'username': 'wworker',
        'permissions': ['PUTAWAY_EXECUTE', 'PICK_ALLOCATE', 'RECEIPT_CREATE', 'CYCLECOUNT_COUNT'],
      },
      'GET /api/master-data/warehouses': [
        {'id': 1, 'code': 'WH-MAIN', 'name': 'Main Distribution Warehouse'}
      ],
      'GET /api/receipts?warehouseId=1': [],
      'GET /api/pick-orders': [],
      'GET /api/cycle-counts': [],
    });

    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
        ],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.enterText(find.widgetWithText(TextField, 'Username'), 'wworker');
    await tester.enterText(find.widgetWithText(TextField, 'Password'), 'Password123!');
    await tester.tap(find.widgetWithText(FilledButton, 'Sign in'));
    await tester.pumpAndSettle();

    // Signed in -> the bottom-nav shell, defaulting to the Scan tab.
    expect(find.text('Scan or type a barcode to look up an item.'), findsOneWidget);
    expect(find.byIcon(Icons.qr_code_scanner), findsWidgets);
    expect(find.byIcon(Icons.move_to_inbox_outlined), findsOneWidget);
    expect(find.byIcon(Icons.shopping_cart_checkout), findsOneWidget);
    expect(find.byIcon(Icons.fact_check_outlined), findsOneWidget);
    expect(find.byIcon(Icons.person_outline), findsOneWidget);
  });
}
