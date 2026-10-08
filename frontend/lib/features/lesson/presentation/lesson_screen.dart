import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/api/api_exception.dart';
import '../../../core/observability/error_reporter.dart';
import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/async_value_view.dart';
import '../../catalog/presentation/catalog_providers.dart';
import '../../catalog/presentation/home_providers.dart';
import '../../progress/presentation/streak_providers.dart';
import '../data/lesson_position_repository.dart';
import '../data/lesson_repository.dart';
import '../domain/full_lesson.dart';
import '../domain/lesson_block.dart';
import '../domain/lesson_position.dart';
import '../domain/media_ref.dart';
import 'lesson_providers.dart';
import 'lesson_step_state.dart';
import 'widgets/content_block.dart';
import 'widgets/exercise_block.dart';

class LessonScreen extends ConsumerWidget {
  const LessonScreen({required this.lessonId, super.key});

  final String lessonId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final AsyncValue<FullLesson> lesson = ref.watch(lessonProvider(lessonId));
    final AsyncValue<LessonPosition> position =
        ref.watch(lessonPositionProvider(lessonId));

    return Scaffold(
      backgroundColor: MateColors.cream,
      body: SafeArea(
        left: false,
        right: false,
        child: Stack(
          children: <Widget>[
            AsyncValueView<FullLesson>(
              value: lesson,
              onRetry: () => ref.invalidate(lessonProvider(lessonId)),
              data: (FullLesson data) {
                if (position.isLoading) {
                  return const Center(child: CircularProgressIndicator());
                }
                final LessonPosition resolved =
                    position.valueOrNull ?? const LessonPosition.notStarted();
                return _LessonBody(
                  lessonId: lessonId,
                  lesson: data,
                  position: resolved,
                );
              },
            ),
            if (!lesson.hasValue)
              Positioned(
                top: 4,
                left: 4,
                child: IconButton(
                  key: const Key('lesson-error-back'),
                  icon: const Icon(Icons.arrow_back),
                  color: MateColors.inkSecondary,
                  onPressed: () {
                    if (context.canPop()) {
                      context.pop();
                    }
                  },
                ),
              ),
          ],
        ),
      ),
    );
  }
}

class _LessonBody extends ConsumerStatefulWidget {
  const _LessonBody({
    required this.lessonId,
    required this.lesson,
    required this.position,
  });

  final String lessonId;
  final FullLesson lesson;
  final LessonPosition position;

  @override
  ConsumerState<_LessonBody> createState() => _LessonBodyState();
}

class _LessonBodyState extends ConsumerState<_LessonBody> {
  late final PageController _pageController;
  bool _completing = false;

  @override
  void initState() {
    super.initState();
    final int resumeIndex = _resumeIndex();
    final int current =
        ref.read(lessonStepControllerProvider(widget.lessonId)).currentIndex;
    final int initial = resumeIndex > current ? resumeIndex : current;
    _pageController = PageController(initialPage: initial);
    if (resumeIndex > 0) {
      Future<void>.microtask(() {
        if (!mounted) {
          return;
        }
        ref
            .read(lessonStepControllerProvider(widget.lessonId).notifier)
            .resumeTo(resumeIndex);
      });
    }
  }

  int _resumeIndex() {
    final String? resumeBlockId = widget.position.resumeBlockId;
    if (resumeBlockId == null) {
      return 0;
    }
    final int index = widget.lesson.blocks
        .indexWhere((LessonBlock block) => block.id == resumeBlockId);
    return index < 0 ? 0 : index;
  }

  @override
  void deactivate() {
    ref.invalidate(trackProgressProvider);
    super.deactivate();
  }

  @override
  void dispose() {
    _pageController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final List<LessonBlock> blocks = widget.lesson.blocks;
    final LessonStepState step =
        ref.watch(lessonStepControllerProvider(widget.lessonId));

    ref.listen<LessonStepState>(
      lessonStepControllerProvider(widget.lessonId),
      (LessonStepState? previous, LessonStepState next) {
        if (!_pageController.hasClients) {
          return;
        }
        final int target = next.currentIndex;
        final int? current = _pageController.page?.round();
        if (current != target) {
          _pageController.animateToPage(
            target,
            duration: const Duration(milliseconds: 280),
            curve: Curves.easeOutCubic,
          );
        }
      },
    );

    final List<String> summary = widget.lesson.summary;
    final bool hasSummary = summary.isNotEmpty;
    final int totalPages = blocks.length + (hasSummary ? 1 : 0);

    return Column(
      key: const Key('lesson-body'),
      children: <Widget>[
        _StepBar(
          step: step.currentIndex,
          total: totalPages,
          onClose: _leave,
          onBack: step.currentIndex > 0 ? _back : null,
        ),
        Expanded(
          child: PageView.builder(
            controller: _pageController,
            physics: const NeverScrollableScrollPhysics(),
            itemCount: totalPages,
            itemBuilder: (BuildContext context, int index) {
              if (index >= blocks.length) {
                return _ResumindoCard(
                  summary: summary,
                  completing: _completing,
                  onComplete: _complete,
                );
              }
              final bool lastPage = index == totalPages - 1;
              return _LessonCard(
                block: blocks[index],
                media: widget.lesson.media,
                tags: index == 0 ? widget.lesson.tags : const <String>[],
                isLast: lastPage,
                completing: _completing,
                onContentContinue: lastPage ? _complete : _advance,
                onExerciseContinue: lastPage ? _complete : _advance,
              );
            },
          ),
        ),
      ],
    );
  }

  void _advance() {
    ref
        .read(lessonStepControllerProvider(widget.lessonId).notifier)
        .unlockAndAdvance();
    final int index =
        ref.read(lessonStepControllerProvider(widget.lessonId)).currentIndex;
    final List<LessonBlock> blocks = widget.lesson.blocks;
    if (index < blocks.length) {
      final ErrorReporter errorReporter = ref.read(errorReporterProvider);
      unawaited(
        ref
            .read(lessonPositionRepositoryProvider)
            .reportReached(widget.lessonId, blocks[index].id)
            .catchError((Object error, StackTrace stackTrace) {
          if (error is BadRequestException) {
            errorReporter.report(error, stackTrace);
          }
        }),
      );
    }
  }

  void _back() {
    ref.read(lessonStepControllerProvider(widget.lessonId).notifier).back();
  }

  void _leave() {
    if (context.canPop()) {
      context.pop();
    }
  }

  Future<void> _complete() async {
    if (_completing) {
      return;
    }
    setState(() => _completing = true);
    try {
      await ref.read(lessonRepositoryProvider).completeLesson(widget.lessonId);
      ref.invalidate(trackDetailProvider);
      ref.invalidate(trackProgressProvider);
      ref.invalidate(streakProvider);
      ref.invalidate(homeOverviewProvider);
      if (!mounted) {
        return;
      }
      context.pushReplacement('/lessons/${widget.lessonId}/done');
    } catch (_) {
      if (mounted) {
        setState(() => _completing = false);
      }
    }
  }
}

class _LessonCard extends StatelessWidget {
  const _LessonCard({
    required this.block,
    required this.media,
    required this.tags,
    required this.isLast,
    required this.completing,
    required this.onContentContinue,
    required this.onExerciseContinue,
  });

  final LessonBlock block;
  final Map<String, MediaRef> media;
  final List<String> tags;
  final bool isLast;
  final bool completing;
  final VoidCallback onContentContinue;
  final VoidCallback onExerciseContinue;

  @override
  Widget build(BuildContext context) {
    return switch (block) {
      ContentBlock(:final String contentMarkdown) => _ContentCard(
          markdown: contentMarkdown,
          media: media,
          tags: tags,
          isLast: isLast,
          completing: completing,
          onContinue: onContentContinue,
        ),
      ExerciseBlock(:final exercise) => _ExerciseCard(
          child: ExerciseBlockView(
            exercise: exercise,
            media: media,
            onContinue: onExerciseContinue,
          ),
        ),
      ExercisePlaceholderBlock() => _ExercisePlaceholderCard(
          isLast: isLast,
          completing: completing,
          onContinue: onExerciseContinue,
        ),
    };
  }
}

class _ExercisePlaceholderCard extends StatelessWidget {
  const _ExercisePlaceholderCard({
    required this.isLast,
    required this.completing,
    required this.onContinue,
  });

  final bool isLast;
  final bool completing;
  final VoidCallback onContinue;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Column(
      children: <Widget>[
        Expanded(
          child: Padding(
            padding: const EdgeInsets.fromLTRB(22, 8, 22, 24),
            child: Center(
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
                      Icons.edit_note,
                      color: MateColors.brandGreen,
                      size: 36,
                    ),
                  ),
                  const SizedBox(height: 18),
                  Text(
                    'Exercício a caminho',
                    style: textTheme.headlineSmall,
                    textAlign: TextAlign.center,
                  ),
                  const SizedBox(height: 8),
                  Text(
                    'Este exercício está sendo preparado. '
                    'Continue para seguir na aula.',
                    style: textTheme.bodyMedium,
                    textAlign: TextAlign.center,
                  ),
                ],
              ),
            ),
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(22, 12, 22, 16),
          child: SizedBox(
            width: double.infinity,
            child: FilledButton.icon(
              key: const Key('lesson-placeholder-continue'),
              onPressed: completing && isLast ? null : onContinue,
              icon: completing && isLast
                  ? const SizedBox(
                      height: 18,
                      width: 18,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        color: MateColors.white,
                      ),
                    )
                  : Icon(isLast ? Icons.check : Icons.arrow_forward, size: 18),
              label: Text(isLast ? 'Concluir aula' : 'Continuar'),
              style: FilledButton.styleFrom(
                backgroundColor: MateColors.brandGreen,
                foregroundColor: MateColors.white,
                padding: const EdgeInsets.symmetric(vertical: 16),
              ),
            ),
          ),
        ),
      ],
    );
  }
}

class _TagStrip extends StatelessWidget {
  const _TagStrip({required this.tags});

  final List<String> tags;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Padding(
      padding: const EdgeInsets.only(bottom: 14),
      child: Wrap(
        spacing: 8,
        runSpacing: 8,
        children: <Widget>[
          for (final String tag in tags)
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
              decoration: BoxDecoration(
                color: MateColors.brandGreenLight,
                borderRadius: BorderRadius.circular(999),
              ),
              child: Text(
                tag,
                style: textTheme.labelSmall?.copyWith(
                  color: MateColors.brandGreenDark,
                  fontWeight: FontWeight.w700,
                  letterSpacing: 0.2,
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _ContentCard extends StatelessWidget {
  const _ContentCard({
    required this.markdown,
    required this.media,
    required this.tags,
    required this.isLast,
    required this.completing,
    required this.onContinue,
  });

  final String markdown;
  final Map<String, MediaRef> media;
  final List<String> tags;
  final bool isLast;
  final bool completing;
  final VoidCallback onContinue;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: <Widget>[
        Expanded(
          child: SingleChildScrollView(
            padding: const EdgeInsets.fromLTRB(22, 8, 22, 24),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: <Widget>[
                if (tags.isNotEmpty) _TagStrip(tags: tags),
                ContentBlockView(markdown: markdown, media: media),
              ],
            ),
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(22, 12, 22, 16),
          child: SizedBox(
            width: double.infinity,
            child: FilledButton.icon(
              key: const Key(
                'lesson-continue',
              ),
              onPressed: completing && isLast ? null : onContinue,
              icon: completing && isLast
                  ? const SizedBox(
                      height: 18,
                      width: 18,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        color: MateColors.white,
                      ),
                    )
                  : Icon(isLast ? Icons.check : Icons.arrow_forward, size: 18),
              label: Text(isLast ? 'Concluir aula' : 'Continuar'),
              style: FilledButton.styleFrom(
                backgroundColor: MateColors.brandGreen,
                foregroundColor: MateColors.white,
                padding: const EdgeInsets.symmetric(vertical: 16),
              ),
            ),
          ),
        ),
      ],
    );
  }
}

class _ResumindoCard extends StatelessWidget {
  const _ResumindoCard({
    required this.summary,
    required this.completing,
    required this.onComplete,
  });

  final List<String> summary;
  final bool completing;
  final VoidCallback onComplete;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Column(
      children: <Widget>[
        Expanded(
          child: SingleChildScrollView(
            padding: const EdgeInsets.fromLTRB(22, 8, 22, 24),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: <Widget>[
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  decoration: BoxDecoration(
                    color: MateColors.brandGreenLight,
                    borderRadius: BorderRadius.circular(999),
                  ),
                  child: Text(
                    'ÚLTIMA ETAPA',
                    style: textTheme.labelSmall?.copyWith(
                      color: MateColors.brandGreenDark,
                      letterSpacing: 0.6,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                ),
                const SizedBox(height: 14),
                Text('Resumindo', style: textTheme.headlineSmall),
                const SizedBox(height: 16),
                for (final String point in summary)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 12),
                    child: Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: <Widget>[
                        Container(
                          height: 24,
                          width: 24,
                          margin: const EdgeInsets.only(top: 1),
                          decoration: const BoxDecoration(
                            color: MateColors.brandGreenLight,
                            shape: BoxShape.circle,
                          ),
                          child: const Icon(
                            Icons.check,
                            size: 14,
                            color: MateColors.brandGreen,
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Text(
                            point,
                            style: textTheme.bodyLarge?.copyWith(
                              fontSize: 15,
                              height: 1.5,
                              color: MateColors.ink,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
              ],
            ),
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(22, 12, 22, 16),
          child: SizedBox(
            width: double.infinity,
            child: FilledButton.icon(
              key: const Key('lesson-finish'),
              onPressed: completing ? null : onComplete,
              icon: completing
                  ? const SizedBox(
                      height: 18,
                      width: 18,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        color: MateColors.white,
                      ),
                    )
                  : const Icon(Icons.check, size: 18),
              label: const Text('Concluir aula'),
              style: FilledButton.styleFrom(
                backgroundColor: MateColors.brandGreen,
                foregroundColor: MateColors.white,
                padding: const EdgeInsets.symmetric(vertical: 16),
              ),
            ),
          ),
        ),
      ],
    );
  }
}

class _ExerciseCard extends StatelessWidget {
  const _ExerciseCard({required this.child});

  final Widget child;

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(22, 8, 22, 24),
      child: child,
    );
  }
}

class _StepBar extends StatelessWidget {
  const _StepBar({
    required this.step,
    required this.total,
    required this.onClose,
    required this.onBack,
  });

  final int step;
  final int total;
  final VoidCallback onClose;
  final VoidCallback? onBack;

  @override
  Widget build(BuildContext context) {
    final double value = total == 0 ? 0 : (step + 1) / total;

    return Padding(
      padding: const EdgeInsets.fromLTRB(8, 8, 16, 4),
      child: Row(
        children: <Widget>[
          IconButton(
            key: const Key('lesson-close'),
            icon: const Icon(Icons.close),
            color: MateColors.inkSecondary,
            onPressed: onClose,
          ),
          if (onBack != null)
            IconButton(
              key: const Key('lesson-back'),
              icon: const Icon(Icons.arrow_back),
              color: MateColors.inkSecondary,
              onPressed: onBack,
            ),
          Expanded(
            child: ClipRRect(
              borderRadius: BorderRadius.circular(999),
              child: LinearProgressIndicator(
                key: const Key('lesson-progress'),
                value: value,
                minHeight: 9,
                backgroundColor: const Color(0x171A1A1A),
                valueColor: const AlwaysStoppedAnimation<Color>(
                  MateColors.brandGreen,
                ),
              ),
            ),
          ),
          const SizedBox(width: 12),
          Text(
            '${step + 1}/$total',
            key: const Key('lesson-step-counter'),
            style: Theme.of(context).textTheme.labelMedium?.copyWith(
                  color: MateColors.brandGreen,
                  fontWeight: FontWeight.w700,
                  fontFeatures: const <FontFeature>[
                    FontFeature.tabularFigures(),
                  ],
                ),
          ),
        ],
      ),
    );
  }
}
