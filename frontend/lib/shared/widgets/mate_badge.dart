import 'package:flutter/material.dart';

import '../../core/theme/mate_colors.dart';

enum MateBadgeState { done, prog, lock, accent }

class MateBadge extends StatelessWidget {
  const MateBadge({required this.state, required this.label, super.key});

  const MateBadge.inProgress({super.key})
      : state = MateBadgeState.prog,
        label = 'Em andamento';

  const MateBadge.notStarted({super.key})
      : state = MateBadgeState.lock,
        label = 'Não iniciada';

  final MateBadgeState state;
  final String label;

  static const Color _progBg = Color(0xFFFEF9E7);
  static const Color _lockBg = Color(0xFFF5F4F2);
  static const Color _lockFg = Color(0xFFA9A69E);

  @override
  Widget build(BuildContext context) {
    final (Color background, Color foreground) = switch (state) {
      MateBadgeState.done => (
          MateColors.brandGreenLight,
          MateColors.brandGreenDark,
        ),
      MateBadgeState.prog => (_progBg, MateColors.goldOnSurface),
      MateBadgeState.lock => (_lockBg, _lockFg),
      MateBadgeState.accent => (MateColors.brandGreen, MateColors.white),
    };

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
      decoration: BoxDecoration(
        color: background,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Text(
        label.toUpperCase(),
        style: Theme.of(context).textTheme.labelSmall?.copyWith(
              color: foreground,
              fontWeight: FontWeight.w700,
              fontSize: 11,
              letterSpacing: 0.3,
            ),
      ),
    );
  }
}
