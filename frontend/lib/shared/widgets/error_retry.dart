import 'package:flutter/material.dart';

import '../../core/theme/mate_colors.dart';

class ErrorRetry extends StatelessWidget {
  const ErrorRetry({
    required this.onRetry,
    this.title = 'Não foi possível carregar',
    this.message = 'Verifique sua conexão e tente de novo. Seus dados estão a salvo.',
    super.key,
  });

  final VoidCallback onRetry;
  final String title;
  final String message;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Center(
      key: const Key('error-retry'),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 32),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: <Widget>[
            Container(
              height: 76,
              width: 76,
              decoration: const BoxDecoration(
                color: MateColors.terracottaSurface,
                shape: BoxShape.circle,
              ),
              child: const Icon(
                Icons.refresh,
                color: MateColors.terracotta,
                size: 34,
              ),
            ),
            const SizedBox(height: 18),
            Text(
              title,
              style: textTheme.headlineSmall,
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 8),
            Text(
              message,
              style: textTheme.bodyMedium,
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 22),
            FilledButton(
              key: const Key('error-retry-button'),
              onPressed: onRetry,
              child: const Text('Tentar novamente'),
            ),
          ],
        ),
      ),
    );
  }
}
