import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/async_value_view.dart';
import '../domain/lesson_summary.dart';
import '../domain/track_detail.dart';
import '../domain/track_progress.dart';
import 'catalog_providers.dart';

enum LessonNodeState { completed, current, upcoming }

class TrackScreen extends ConsumerWidget {
  const TrackScreen({required this.trackId, super.key});

  final String trackId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final AsyncValue<TrackDetail> detail =
        ref.watch(trackDetailProvider(trackId));

    return Scaffold(
      backgroundColor: MateColors.cream,
      appBar: AppBar(backgroundColor: MateColors.cream),
      body: SafeArea(
        top: false,
        left: false,
        right: false,
        child: AsyncValueView<TrackDetail>(
          value: detail,
          onRetry: () => ref.invalidate(trackDetailProvider(trackId)),
          isEmpty: (TrackDetail data) => data.lessons.isEmpty,
          empty: () => const _TrackEmpty(),
          data: (TrackDetail data) {
            final AsyncValue<TrackProgress> progress =
                ref.watch(trackProgressProvider(trackId));
            return _Trilha(detail: data, progress: progress);
          },
        ),
      ),
    );
  }
}

class _Trilha extends StatelessWidget {
  const _Trilha({required this.detail, required this.progress});

  final TrackDetail detail;
  final AsyncValue<TrackProgress> progress;

  @override
  Widget build(BuildContext context) {
    final int completed = progress.maybeWhen(
      data: (TrackProgress value) => value.completedLessons,
      orElse: () => 0,
    );
    final int total = progress.maybeWhen(
      data: (TrackProgress value) => value.totalLessons,
      orElse: () => detail.lessons.length,
    );

    return ListView(
      key: const Key('track-trilha'),
      padding: const EdgeInsets.fromLTRB(20, 4, 20, 32),
      children: <Widget>[
        _TrilhaHeader(
          title: detail.title,
          completed: completed,
          total: total,
        ),
        const SizedBox(height: 24),
        for (int i = 0; i < detail.lessons.length; i++)
          _LessonNode(
            lesson: detail.lessons[i],
            index: i,
            state: _stateFor(i, completed),
            isFirst: i == 0,
            isLast: i == detail.lessons.length - 1,
          ),
      ],
    );
  }

  LessonNodeState _stateFor(int index, int completed) {
    if (index < completed) {
      return LessonNodeState.completed;
    }
    if (index == completed) {
      return LessonNodeState.current;
    }
    return LessonNodeState.upcoming;
  }
}

class _TrilhaHeader extends StatelessWidget {
  const _TrilhaHeader({
    required this.title,
    required this.completed,
    required this.total,
  });

  final String title;
  final int completed;
  final int total;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Row(
      children: <Widget>[
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: <Widget>[
              Text(title, style: textTheme.titleLarge),
              const SizedBox(height: 4),
              Text(
                '$completed de $total aulas concluídas',
                key: const Key('track-progress-label'),
                style: textTheme.bodySmall,
              ),
            ],
          ),
        ),
        const SizedBox(width: 16),
        _ProgressRing(completed: completed, total: total),
      ],
    );
  }
}

class _ProgressRing extends StatelessWidget {
  const _ProgressRing({required this.completed, required this.total});

  final int completed;
  final int total;

  @override
  Widget build(BuildContext context) {
    final double value = total == 0 ? 0 : completed / total;
    return SizedBox(
      height: 44,
      width: 44,
      child: Stack(
        alignment: Alignment.center,
        children: <Widget>[
          SizedBox(
            height: 44,
            width: 44,
            child: CircularProgressIndicator(
              value: value,
              strokeWidth: 5,
              backgroundColor: MateColors.hairline,
              valueColor: const AlwaysStoppedAnimation<Color>(
                MateColors.brandGreen,
              ),
            ),
          ),
          Text(
            '$completed/$total',
            style: Theme.of(context).textTheme.labelSmall?.copyWith(
                  color: MateColors.brandGreen,
                ),
          ),
        ],
      ),
    );
  }
}

class _LessonNode extends StatelessWidget {
  const _LessonNode({
    required this.lesson,
    required this.index,
    required this.state,
    required this.isFirst,
    required this.isLast,
  });

  final LessonSummary lesson;
  final int index;
  final LessonNodeState state;
  final bool isFirst;
  final bool isLast;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return IntrinsicHeight(
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: <Widget>[
          SizedBox(
            width: 62,
            child: Column(
              children: <Widget>[
                _Connector(visible: !isFirst),
                _NodeCircle(state: state),
                _Connector(visible: !isLast),
              ],
            ),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 10),
              child: Material(
                color: MateColors.white,
                borderRadius: BorderRadius.circular(16),
                child: InkWell(
                  key: Key('lesson-node-${lesson.id}'),
                  borderRadius: BorderRadius.circular(16),
                  onTap: () => context.push('/lessons/${lesson.id}'),
                  child: Container(
                    padding: const EdgeInsets.fromLTRB(14, 14, 14, 14),
                    decoration: BoxDecoration(
                      borderRadius: BorderRadius.circular(16),
                      border: Border.all(color: MateColors.hairline),
                    ),
                    child: Row(
                      children: <Widget>[
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: <Widget>[
                              Text(
                                'Aula ${index + 1}',
                                style: textTheme.labelSmall,
                              ),
                              const SizedBox(height: 2),
                              Text(lesson.title, style: textTheme.titleMedium),
                            ],
                          ),
                        ),
                        if (state == LessonNodeState.current)
                          const _StatePill(
                            label: 'COMEÇAR',
                            background: MateColors.brandGreen,
                            foreground: MateColors.white,
                          )
                        else if (state == LessonNodeState.completed)
                          const _StatePill(
                            label: 'CONCLUÍDA',
                            background: MateColors.brandGreenLight,
                            foreground: MateColors.brandGreenDark,
                          ),
                      ],
                    ),
                  ),
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _NodeCircle extends StatelessWidget {
  const _NodeCircle({required this.state});

  final LessonNodeState state;

  @override
  Widget build(BuildContext context) {
    switch (state) {
      case LessonNodeState.completed:
        return _circle(
          color: MateColors.brandGreen,
          child: const Icon(Icons.check, color: MateColors.white, size: 26),
        );
      case LessonNodeState.current:
        return Container(
          height: 54,
          width: 54,
          decoration: BoxDecoration(
            color: MateColors.white,
            shape: BoxShape.circle,
            border: Border.all(color: MateColors.gold, width: 3.5),
          ),
          child: Center(
            child: Container(
              height: 14,
              width: 14,
              decoration: const BoxDecoration(
                color: MateColors.gold,
                shape: BoxShape.circle,
              ),
            ),
          ),
        );
      case LessonNodeState.upcoming:
        return Opacity(
          opacity: 0.55,
          child: _circle(
            color: const Color(0xFFDEDAD4),
            child: const Icon(
              Icons.lock_outline,
              color: Color(0xFFA19D93),
              size: 22,
            ),
          ),
        );
    }
  }

  Widget _circle({required Color color, required Widget child}) {
    return Container(
      height: 54,
      width: 54,
      alignment: Alignment.center,
      decoration: BoxDecoration(color: color, shape: BoxShape.circle),
      child: child,
    );
  }
}

class _Connector extends StatelessWidget {
  const _Connector({required this.visible});

  final bool visible;

  @override
  Widget build(BuildContext context) {
    return Expanded(
      child: Center(
        child: Container(
          width: 4,
          color: visible ? const Color(0xFFEFE9DC) : Colors.transparent,
        ),
      ),
    );
  }
}

class _StatePill extends StatelessWidget {
  const _StatePill({
    required this.label,
    required this.background,
    required this.foreground,
  });

  final String label;
  final Color background;
  final Color foreground;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
      decoration: BoxDecoration(
        color: background,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Text(
        label,
        style: Theme.of(context).textTheme.labelSmall?.copyWith(
              color: foreground,
              letterSpacing: 0.4,
            ),
      ),
    );
  }
}

class _TrackEmpty extends StatelessWidget {
  const _TrackEmpty();

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Center(
      key: const Key('track-empty'),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 32),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: <Widget>[
            Container(
              height: 76,
              width: 76,
              decoration: const BoxDecoration(
                color: MateColors.brandGreenLight,
                shape: BoxShape.circle,
              ),
              child: const Icon(
                Icons.menu_book_outlined,
                color: MateColors.brandGreen,
                size: 34,
              ),
            ),
            const SizedBox(height: 18),
            Text(
              'Ainda não há aulas por aqui',
              style: textTheme.headlineSmall,
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 8),
            Text(
              'Esta trilha está sendo preparada…',
              style: textTheme.bodyMedium,
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }
}
