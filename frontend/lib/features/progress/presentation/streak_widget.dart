import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/theme/mate_colors.dart';
import '../domain/streak.dart';
import 'streak_providers.dart';

class StreakWidget extends ConsumerWidget {
  const StreakWidget({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final AsyncValue<Streak?> streak = ref.watch(streakProvider);

    return streak.maybeWhen(
      data: (Streak? value) =>
          value == null ? const SizedBox.shrink() : _StreakChip(streak: value),
      orElse: () => const SizedBox.shrink(),
    );
  }
}

class _StreakChip extends StatelessWidget {
  const _StreakChip({required this.streak});

  final Streak streak;

  @override
  Widget build(BuildContext context) {
    return Container(
      key: const Key('streak-widget'),
      alignment: Alignment.centerLeft,
      margin: const EdgeInsets.only(bottom: 14),
      child: _StreakBadge(streak: streak),
    );
  }
}

class _StreakBadge extends StatelessWidget {
  const _StreakBadge({required this.streak});

  static const Color _flameStroke = Color(0xFFE8923A);
  static const Color _surfaceTop = Color(0xFFFFF6E0);
  static const Color _surfaceBottom = Color(0xFFFDEFC8);

  final Streak streak;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;

    return Container(
      padding: const EdgeInsets.fromLTRB(12, 7, 14, 7),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: <Color>[_surfaceTop, _surfaceBottom],
        ),
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: MateColors.gold),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: <Widget>[
          const Icon(
            Icons.local_fire_department_rounded,
            color: _flameStroke,
            size: 20,
          ),
          const SizedBox(width: 6),
          Text(
            '${streak.currentStreak}',
            style: textTheme.titleMedium?.copyWith(
              color: MateColors.goldOnSurface,
              fontWeight: FontWeight.w800,
              fontFeatures: const <FontFeature>[FontFeature.tabularFigures()],
            ),
          ),
          const SizedBox(width: 5),
          Text(
            _label(streak.currentStreak),
            style: textTheme.bodySmall?.copyWith(
              color: MateColors.goldOnSurface,
              fontWeight: FontWeight.w600,
            ),
          ),
          if (streak.longestStreak > streak.currentStreak) ...<Widget>[
            const SizedBox(width: 8),
            Text(
              'recorde ${streak.longestStreak}',
              style: textTheme.labelSmall?.copyWith(
                color: MateColors.goldOnSurface.withValues(alpha: 0.7),
                fontWeight: FontWeight.w600,
                fontFeatures: const <FontFeature>[
                  FontFeature.tabularFigures(),
                ],
              ),
            ),
          ],
        ],
      ),
    );
  }

  String _label(int days) => days == 1 ? 'dia seguido' : 'dias seguidos';
}
