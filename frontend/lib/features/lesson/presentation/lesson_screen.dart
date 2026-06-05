import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/async_value_view.dart';
import '../../catalog/presentation/catalog_providers.dart';
import '../data/lesson_repository.dart';
import '../domain/full_lesson.dart';
import '../domain/lesson_block.dart';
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

    return Scaffold(
      backgroundColor: MateColors.cream,
      body: SafeArea(
        left: false,
        right: false,
        child: AsyncValueView<FullLesson>(
          value: lesson,
          onRetry: () => ref.invalidate(lessonProvider(lessonId)),
          data: (FullLesson data) =>
              _LessonBody(lessonId: lessonId, lesson: data),
        ),
      ),
    );
  }
}

class _LessonBody extends ConsumerStatefulWidget {
  const _LessonBody({required this.lessonId, required this.lesson});

  final String lessonId;
  final FullLesson lesson;

  @override
  ConsumerState<_LessonBody> createState() => _LessonBodyState();
}

class _LessonBodyState extends ConsumerState<_LessonBody> {
  late final PageController _pageController;
  bool _completing = false;

  @override
  void initState() {
    super.initState();
    final int initial =
        ref.read(lessonStepControllerProvider(widget.lessonId)).currentIndex;
    _pageController = PageController(initialPage: initial);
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

    return Column(
      key: const Key('lesson-body'),
      children: <Widget>[
        _StepBar(
          step: step.currentIndex,
          total: blocks.length,
          onClose: _leave,
          onBack: step.currentIndex > 0 ? _back : null,
        ),
        Expanded(
          child: PageView.builder(
            controller: _pageController,
            physics: const NeverScrollableScrollPhysics(),
            itemCount: blocks.length,
            itemBuilder: (BuildContext context, int index) {
              return _LessonCard(
                block: blocks[index],
                isLast: index == blocks.length - 1,
                completing: _completing,
                onContentContinue:
                    index == blocks.length - 1 ? _complete : _advance,
                onExerciseContinue:
                    index == blocks.length - 1 ? _complete : _advance,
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
      if (!mounted) {
        return;
      }
      if (context.canPop()) {
        context.pop();
      }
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
    required this.isLast,
    required this.completing,
    required this.onContentContinue,
    required this.onExerciseContinue,
  });

  final LessonBlock block;
  final bool isLast;
  final bool completing;
  final VoidCallback onContentContinue;
  final VoidCallback onExerciseContinue;

  @override
  Widget build(BuildContext context) {
    return switch (block) {
      ContentBlock(:final String contentMarkdown) => _ContentCard(
          markdown: contentMarkdown,
          isLast: isLast,
          completing: completing,
          onContinue: onContentContinue,
        ),
      ExerciseBlock(:final exercise) => _ExerciseCard(
          child: ExerciseBlockView(
            exercise: exercise,
            onContinue: onExerciseContinue,
          ),
        ),
    };
  }
}

class _ContentCard extends StatelessWidget {
  const _ContentCard({
    required this.markdown,
    required this.isLast,
    required this.completing,
    required this.onContinue,
  });

  final String markdown;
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
            child: ContentBlockView(markdown: markdown),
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
