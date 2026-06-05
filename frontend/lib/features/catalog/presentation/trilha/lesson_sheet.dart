import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import '../../../../core/theme/mate_colors.dart';
import '../../../../shared/widgets/mate_badge.dart';
import '../../../../shared/widgets/mate_progress_bar.dart';
import '../../domain/lesson_summary.dart';
import 'trilha_node_state.dart';
import 'wavy_cap_painter.dart';

Future<void> showLessonSheet(
  BuildContext context, {
  required LessonSummary lesson,
  required TrilhaNodeState state,
  required int aulaNumber,
}) {
  return showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    backgroundColor: Colors.transparent,
    barrierColor: const Color(0x521A1A1A),
    builder: (BuildContext sheetContext) {
      return LessonSheet(
        lesson: lesson,
        state: state,
        aulaNumber: aulaNumber,
      );
    },
  );
}

class LessonSheet extends StatelessWidget {
  const LessonSheet({
    required this.lesson,
    required this.state,
    required this.aulaNumber,
    super.key,
  });

  final LessonSummary lesson;
  final TrilhaNodeState state;
  final int aulaNumber;

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      top: false,
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: <Widget>[
          SizedBox(
            height: 26,
            width: double.infinity,
            child: CustomPaint(painter: const WavyCapPainter()),
          ),
          _Header(aulaNumber: aulaNumber, title: lesson.title),
          _Body(lesson: lesson, state: state),
        ],
      ),
    );
  }
}

class _Header extends StatelessWidget {
  const _Header({required this.aulaNumber, required this.title});

  final int aulaNumber;
  final String title;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Container(
      width: double.infinity,
      color: MateColors.brandGreen,
      padding: const EdgeInsets.fromLTRB(24, 6, 24, 18),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: <Widget>[
          Center(
            child: Container(
              height: 4,
              width: 40,
              margin: const EdgeInsets.only(bottom: 14),
              decoration: BoxDecoration(
                color: MateColors.white.withValues(alpha: 0.5),
                borderRadius: BorderRadius.circular(999),
              ),
            ),
          ),
          Text(
            'AULA $aulaNumber',
            style: textTheme.labelSmall?.copyWith(
              color: MateColors.white.withValues(alpha: 0.78),
              fontWeight: FontWeight.w700,
              letterSpacing: 0.4,
            ),
          ),
          const SizedBox(height: 4),
          Text(
            title,
            style: textTheme.headlineSmall?.copyWith(
              color: MateColors.white,
              fontSize: 23,
              fontWeight: FontWeight.w700,
            ),
          ),
        ],
      ),
    );
  }
}

class _Body extends StatelessWidget {
  const _Body({required this.lesson, required this.state});

  final LessonSummary lesson;
  final TrilhaNodeState state;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final bool hasMetrics =
        lesson.exerciseCount != null || lesson.estimatedMinutes != null;
    final bool hasProgress =
        lesson.completedExercises != null && lesson.totalExercises != null;

    return Container(
      width: double.infinity,
      color: MateColors.white,
      padding: const EdgeInsets.fromLTRB(24, 20, 24, 16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        children: <Widget>[
          MateBadge(state: _badgeState, label: _badgeLabel),
          if (lesson.description != null) ...<Widget>[
            const SizedBox(height: 14),
            Text(
              lesson.description!,
              style: textTheme.bodyMedium?.copyWith(
                color: MateColors.inkSecondary,
                height: 1.55,
              ),
            ),
          ],
          if (hasMetrics) ...<Widget>[
            const SizedBox(height: 16),
            _Metrics(
              exerciseCount: lesson.exerciseCount,
              estimatedMinutes: lesson.estimatedMinutes,
            ),
          ],
          if (hasProgress) ...<Widget>[
            const SizedBox(height: 16),
            Row(
              children: <Widget>[
                Expanded(
                  child: MateProgressBar(
                    value: lesson.completedExercises!,
                    total: lesson.totalExercises!,
                    color: MateColors.gold,
                  ),
                ),
                const SizedBox(width: 10),
                Text(
                  '${lesson.completedExercises}/${lesson.totalExercises}',
                  style: textTheme.labelSmall?.copyWith(
                    color: MateColors.inkTertiary,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ],
            ),
          ],
          const SizedBox(height: 18),
          _ActionButton(lesson: lesson, state: state),
        ],
      ),
    );
  }

  MateBadgeState get _badgeState {
    switch (state) {
      case TrilhaNodeState.done:
        return MateBadgeState.done;
      case TrilhaNodeState.current:
        return MateBadgeState.prog;
      case TrilhaNodeState.locked:
        return MateBadgeState.lock;
    }
  }

  String get _badgeLabel {
    switch (state) {
      case TrilhaNodeState.done:
        return 'Concluída';
      case TrilhaNodeState.current:
        return 'Em andamento';
      case TrilhaNodeState.locked:
        return 'Bloqueada';
    }
  }
}

class _Metrics extends StatelessWidget {
  const _Metrics({
    required this.exerciseCount,
    required this.estimatedMinutes,
  });

  final int? exerciseCount;
  final int? estimatedMinutes;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final TextStyle? style = textTheme.bodySmall?.copyWith(
      color: MateColors.inkSecondary,
      fontWeight: FontWeight.w600,
      fontSize: 13,
    );
    return Row(
      children: <Widget>[
        if (exerciseCount != null) ...<Widget>[
          const Icon(
            Icons.track_changes,
            size: 17,
            color: MateColors.brandGreen,
          ),
          const SizedBox(width: 6),
          Text('$exerciseCount exercícios', style: style),
        ],
        if (exerciseCount != null && estimatedMinutes != null)
          const SizedBox(width: 18),
        if (estimatedMinutes != null) ...<Widget>[
          const Icon(
            Icons.schedule,
            size: 17,
            color: MateColors.brandGreen,
          ),
          const SizedBox(width: 6),
          Text('~$estimatedMinutes min', style: style),
        ],
      ],
    );
  }
}

class _ActionButton extends StatelessWidget {
  const _ActionButton({required this.lesson, required this.state});

  final LessonSummary lesson;
  final TrilhaNodeState state;

  @override
  Widget build(BuildContext context) {
    final bool locked = state == TrilhaNodeState.locked;
    final bool done = state == TrilhaNodeState.done;
    final String label = locked
        ? 'Bloqueada'
        : done
            ? 'Revisar aula'
            : 'Continuar aula';

    return SizedBox(
      width: double.infinity,
      child: FilledButton.icon(
        key: const Key('sheet-continue'),
        onPressed: locked
            ? null
            : () {
                Navigator.of(context).pop();
                context.push('/lessons/${lesson.id}');
              },
        icon: done || locked
            ? const SizedBox.shrink()
            : const Icon(Icons.arrow_forward, size: 20),
        label: Text(label),
      ),
    );
  }
}
