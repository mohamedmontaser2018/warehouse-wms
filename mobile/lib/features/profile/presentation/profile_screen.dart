import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../authentication/presentation/auth_controller.dart';

class ProfileScreen extends ConsumerWidget {
  const ProfileScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final authState = ref.watch(authControllerProvider);

    return authState.when(
      loading: () => const Center(child: CircularProgressIndicator()),
      error: (_, __) => const Center(child: Text('Failed to load profile.')),
      data: (session) {
        if (session == null) return const Center(child: Text('Not signed in.'));
        return ListView(
          padding: const EdgeInsets.all(16),
          children: [
            CircleAvatar(radius: 32, child: Text(session.username[0].toUpperCase())),
            const SizedBox(height: 12),
            Text(session.username, style: Theme.of(context).textTheme.titleLarge),
            const SizedBox(height: 16),
            Text('Permissions', style: Theme.of(context).textTheme.titleSmall),
            const SizedBox(height: 8),
            Wrap(
              spacing: 6,
              runSpacing: 6,
              children: session.permissions
                  .map((p) => Chip(label: Text(p, style: const TextStyle(fontSize: 11))))
                  .toList(),
            ),
            const SizedBox(height: 24),
            FilledButton.tonal(
              onPressed: () => ref.read(authControllerProvider.notifier).logout(),
              child: const Text('Log out'),
            ),
          ],
        );
      },
    );
  }
}
