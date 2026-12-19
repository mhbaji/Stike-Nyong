import 'package:flutter/material.dart';

import '../../l10n/app_strings.dart';

/// Placeholder main screen. The connection indicator is already in place;
/// joysticks and buttons arrive in Phase 2.
class HomeScreen extends StatelessWidget {
  const HomeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final t = AppStrings.of(context);
    final scheme = Theme.of(context).colorScheme;

    return Scaffold(
      body: SafeArea(
        child: Stack(
          children: [
            Positioned(
              top: 12,
              left: 16,
              child: Row(
                children: [
                  Icon(Icons.circle, size: 14, color: scheme.outline),
                  const SizedBox(width: 8),
                  Text(t.statusDisconnected),
                ],
              ),
            ),
            Center(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(
                    t.appName,
                    style: Theme.of(context).textTheme.headlineMedium,
                  ),
                  const SizedBox(height: 8),
                  Text(t.setupReady),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}
