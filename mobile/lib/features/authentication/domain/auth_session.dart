class AuthSession {
  final String username;
  final List<String> permissions;

  const AuthSession({required this.username, required this.permissions});

  bool hasPermission(String code) => permissions.contains(code);
}
