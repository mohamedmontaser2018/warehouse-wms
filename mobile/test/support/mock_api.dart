import 'dart:convert';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

/// Builds a [MockClient] that routes requests by "METHOD path" to a canned
/// JSON response, so tests exercise the real ApiClient/repository/controller
/// code paths against a fake transport instead of a real backend - the
/// mobile app never connects to Postgres, and neither should its tests.
///
/// [onRequest] (optional) is invoked for every matched request, letting a
/// test count/inspect calls (e.g. to prove a duplicate scan makes exactly
/// one network call rather than a flood of them).
http.Client buildMockHttpClient(
  Map<String, Object?> routes, {
  Map<String, int>? statusOverrides,
  void Function(String key)? onRequest,
}) {
  return MockClient((request) async {
    final key = '${request.method} ${request.url.path}${request.url.query.isNotEmpty ? '?${request.url.query}' : ''}';
    final matchedKey = routes.keys.firstWhere(
      (k) => k == key || k == '${request.method} ${request.url.path}',
      orElse: () => '',
    );
    if (matchedKey.isEmpty) {
      return http.Response(
        jsonEncode({'status': 404, 'code': 'NOT_FOUND', 'message': 'No mock route for $key'}),
        404,
      );
    }
    onRequest?.call(matchedKey);
    final status = statusOverrides?[matchedKey] ?? 200;
    return http.Response(jsonEncode(routes[matchedKey]), status);
  });
}
