import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/theme/mate_colors.dart';
import '../../progress/domain/streak.dart';
import '../../progress/presentation/streak_providers.dart';
import '../domain/full_lesson.dart';
import 'lesson_providers.dart';
import 'widgets/celebration_animation.dart';

class CelebrationScreen extends ConsumerWidget {
  const CelebrationScreen({required this.lessonId, super.key});

  final String lessonId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final FullLesson? lesson = ref.watch(lessonProvider(lessonId)).maybeWhen(
          data: (FullLesson value) => value,
          orElse: () => null,
        );
    final int? streak = ref.watch(streakProvider).maybeWhen(
          data: (Streak? value) => value?.currentStreak,
          orElse: () => null,
        );
    final String title = lesson?.title ?? 'Aula concluída';
    final int exercises = lesson?.exerciseCount ?? 0;

    return Scaffold(
      key: const Key('celebration-screen'),
      backgroundColor: MateColors.cream,
      body: Stack(
        children: <Widget>[
          const Positioned.fill(child: CelebrationAnimation()),
          SafeArea(
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 32),
              child: Column(
                children: <Widget>[
                  const Spacer(flex: 5),
                  const CelebrationMedallion(),
                  const SizedBox(height: 26),
                  Text(
                    'Mandou bem!',
                    style: textTheme.headlineMedium?.copyWith(
                      fontSize: 27,
                      fontWeight: FontWeight.w800,
                      letterSpacing: -0.5,
                    ),
                  ),
                  const SizedBox(height: 8),
                  Text.rich(
                    TextSpan(
                      text: 'Você concluiu ',
                      style: textTheme.bodyMedium?.copyWith(fontSize: 15),
                      children: <InlineSpan>[
                        TextSpan(
                          text: title,
                          style: textTheme.bodyMedium?.copyWith(
                            fontSize: 15,
                            color: MateColors.ink,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ],
                    ),
                    textAlign: TextAlign.center,
                  ),
                  const SizedBox(height: 26),
                  Row(
                    children: <Widget>[
                      Expanded(
                        child: _StatCard(
                          value: '$exercises/$exercises',
                          label: 'exercícios',
                          valueColor: MateColors.brandGreen,
                        ),
                      ),
                      if (streak != null) ...<Widget>[
                        const SizedBox(width: 12),
                        Expanded(
                          child: _StatCard(
                            value: '$streak',
                            label: 'dias seguidos',
                            valueColor: MateColors.streakFlame,
                            icon: Icons.local_fire_department_rounded,
                          ),
                        ),
                      ],
                    ],
                  ),
                  const Spacer(flex: 6),
                  SizedBox(
                    width: double.infinity,
                    child: FilledButton.icon(
                      key: const Key('celebration-back'),
                      onPressed: () {
                        if (context.canPop()) {
                          context.pop();
                        }
                      },
                      icon: const Icon(Icons.arrow_forward, size: 18),
                      label: const Text('Voltar à trilha'),
                      style: FilledButton.styleFrom(
                        backgroundColor: MateColors.brandGreen,
                        foregroundColor: MateColors.white,
                        padding: const EdgeInsets.symmetric(vertical: 16),
                      ),
                    ),
                  ),
                  const SizedBox(height: 14),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _StatCard extends StatelessWidget {
  const _StatCard({
    required this.value,
    required this.label,
    required this.valueColor,
    this.icon,
  });

  final String value;
  final String label;
  final Color valueColor;
  final IconData? icon;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 16),
      decoration: BoxDecoration(
        color: MateColors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: MateColors.hairline),
      ),
      child: Column(
        children: <Widget>[
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: <Widget>[
              if (icon != null) ...<Widget>[
                Icon(icon, color: valueColor, size: 20),
                const SizedBox(width: 4),
              ],
              Text(
                value,
                style: textTheme.headlineSmall?.copyWith(
                  fontSize: 24,
                  fontWeight: FontWeight.w800,
                  color: valueColor,
                ),
              ),
            ],
          ),
          const SizedBox(height: 2),
          Text(label, style: textTheme.bodySmall?.copyWith(fontSize: 12)),
        ],
      ),
    );
  }
}
