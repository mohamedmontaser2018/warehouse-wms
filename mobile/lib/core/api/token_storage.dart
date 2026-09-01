import 'package:shared_preferences/shared_preferences.dart';

/// Persists the JWT access/refresh tokens and lightweight session info
/// across app restarts using SharedPreferences.
class TokenStorage {
  static const _accessTokenKey = 'wms_access_token';
  static const _refreshTokenKey = 'wms_refresh_token';
  static const _usernameKey = 'wms_username';
  static const _permissionsKey = 'wms_permissions';

  Future<void> saveSession({
    required String accessToken,
    required String refreshToken,
    required String username,
    required List<String> permissions,
  }) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_accessTokenKey, accessToken);
    await prefs.setString(_refreshTokenKey, refreshToken);
    await prefs.setString(_usernameKey, username);
    await prefs.setStringList(_permissionsKey, permissions);
  }

  Future<String?> readAccessToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_accessTokenKey);
  }

  Future<String?> readRefreshToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_refreshTokenKey);
  }

  Future<String?> readUsername() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_usernameKey);
  }

  Future<List<String>> readPermissions() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getStringList(_permissionsKey) ?? const [];
  }

  Future<void> clear() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_accessTokenKey);
    await prefs.remove(_refreshTokenKey);
    await prefs.remove(_usernameKey);
    await prefs.remove(_permissionsKey);
  }
}
