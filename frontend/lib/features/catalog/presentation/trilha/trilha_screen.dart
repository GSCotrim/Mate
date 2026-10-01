import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/theme/mate_colors.dart';
import '../../../../shared/widgets/async_value_view.dart';
import '../../../../shared/widgets/progress_ring.dart';
import '../../domain/lesson_summary.dart';
import '../../domain/track_detail.dart';
import '../../domain/track_progress.dart';
import '../catalog_providers.dart';
import 'lesson_sheet.dart';
import 'trilha_node_state.dart';
import 'trilha_scene.dart';

class TrilhaScreen extends ConsumerWidget {
  const TrilhaScreen({required this.trackId, super.key});

  final String trackId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final AsyncValue<TrackDetail> detail =
        ref.watch(trackDetailProvider(trackId));
    final AsyncValue<TrackProgress> progress =
        ref.watch(trackProgressProvider(trackId));

    return Scaffold(
      key: const Key('track-trilha'),
      backgroundColor: MateColors.cream,
      body: SafeArea(
        child: AsyncValueView<TrackDetail>(
          value: detail,
          onRetry: () => ref.invalidate(trackDetailProvider(trackId)),
          isEmpty: (TrackDetail data) => data.lessons.isEmpty,
          empty: () => const _TrilhaEmpty(),
          data: (TrackDetail data) {
            final int completed = progress.maybeWhen(
              data: (TrackProgress value) => value.completedLessons,
              orElse: () => 0,
            );
            final int total = progress.maybeWhen(
              data: (TrackProgress value) => value.totalLessons,
              orElse: () => data.lessons.length,
            );
            final int? currentLessonPercent = progress.maybeWhen<int?>(
              data: (TrackProgress value) => completed < data.lessons.length
                  ? value.percentFor(data.lessons[completed].id)
                  : null,
              orElse: () => null,
            );
            return Column(
              children: <Widget>[
                _TrilhaHeader(
                  title: data.title,
                  completed: completed,
                  total: total,
                ),
                Expanded(
                  child: TrilhaScene(
                    lessons: data.lessons,
                    completed: completed,
                    currentLessonPercent: currentLessonPercent,
                    onTapLesson: (
                      LessonSummary lesson,
                      TrilhaNodeState state,
                      int index,
                    ) {
                      showLessonSheet(
                        context,
                        lesson: lesson,
                        state: state,
                        aulaNumber: index + 1,
                        percent: progress.maybeWhen(
                          data: (TrackProgress value) =>
                              value.percentFor(lesson.id),
                          orElse: () => 0,
                        ),
                      );
                    },
                  ),
                ),
              ],
            );
          },
        ),
      ),
    );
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
    return Container(
      decoration: const BoxDecoration(
        color: MateColors.cream,
        border: Border(bottom: BorderSide(color: MateColors.hairline)),
      ),
      padding: const EdgeInsets.fromLTRB(8, 2, 18, 14),
      child: Row(
        children: <Widget>[
          IconButton(
            icon: const Icon(Icons.chevron_left, color: MateColors.ink),
            iconSize: 26,
            onPressed: () => Navigator.of(context).maybePop(),
          ),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: <Widget>[
                Text(
                  title,
                  style: textTheme.titleLarge?.copyWith(
                    fontSize: 19,
                    fontWeight: FontWeight.w700,
                  ),
                ),
                const SizedBox(height: 1),
                Text(
                  '$completed de $total aulas concluídas',
                  key: const Key('track-progress-label'),
                  style: textTheme.bodySmall,
                ),
              ],
            ),
          ),
          const SizedBox(width: 12),
          ProgressRing(
            value: completed,
            total: total,
            size: 44,
            strokeWidth: 5,
          ),
        ],
      ),
    );
  }
}

class _TrilhaEmpty extends StatelessWidget {
  const _TrilhaEmpty();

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
