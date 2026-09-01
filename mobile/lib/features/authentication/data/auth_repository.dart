import '../../../core/api/api_client.dart';
import '../../../core/api/token_storage.dart';
import '../domain/auth_session.dart';

class AuthRepository {
  final ApiClient apiClient;
  final TokenStorage tokenStorage;

  AuthRepository({required this.apiClient, required this.tokenStorage});

  Future<AuthSession> login(String username, String password) async {
    final response = await apiClient.post(
      '/api/auth/login',
      body: {'username': username, 'password': password},
      auth: false,
    ) as Map<String, dynamic>;

    final accessToken = response['accessToken'] as String;
    final refreshToken = response['refreshToken'] as String;
    final permissions = List<String>.from(response['permissions'] as List);
    final actualUsername = response['username'] as String;

    await tokenStorage.saveSession(
      accessToken: accessToken,
      refreshToken: refreshToken,
      username: actualUsername,
      permissions: permissions,
    );

    return AuthSession(username: actualUsername, permissions: permissions);
  }

  Future<AuthSession?> restoreSession() async {
    final token = await tokenStorage.readAccessToken();
    if (token == null) return null;
    final username = await tokenStorage.readUsername();
    final permissions = await tokenStorage.readPermissions();
    if (username == null) return null;
    return AuthSession(username: username, permissions: permissions);
  }

  Future<void> logout() => tokenStorage.clear();
}
