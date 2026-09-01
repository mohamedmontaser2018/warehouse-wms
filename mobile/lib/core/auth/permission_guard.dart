import 'package:flutter/widgets.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../features/authentication/presentation/auth_controller.dart';

/// Cross-cutting RBAC helper: renders [child] only when the signed-in user's
/// session (see features/authentication) carries [permission], otherwise
/// renders [fallback] (or nothing). Keeps permission-gating logic out of
/// individual feature screens - a screen just declares which permission an
/// action needs.
class PermissionGuard extends ConsumerWidget {
  final String permission;
  final Widget child;
  final Widget? fallback;

  const PermissionGuard({super.key, required this.permission, required this.child, this.fallback});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final session = ref.watch(authControllerProvider).valueOrNull;
    final allowed = session?.hasPermission(permission) ?? false;
    if (allowed) return child;
    return fallback ?? const SizedBox.shrink();
  }
}

/// Non-widget helper for imperative checks (e.g. gating a button's onTap).
bool hasPermission(WidgetRef ref, String permission) {
  final session = ref.read(authControllerProvider).valueOrNull;
  return session?.hasPermission(permission) ?? false;
}
