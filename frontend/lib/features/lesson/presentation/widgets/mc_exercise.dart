import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/content/lesson_content.dart';
import '../../../../core/theme/mate_colors.dart';
import '../../domain/exercise.dart';
import '../../domain/exercise_option.dart';
import '../../domain/media_ref.dart';
import '../answer_state.dart';
import '../lesson_providers.dart';
import 'verdict_bar.dart';

enum OptionTone { idle, selected, correct, wrong, muted }

class McExercise extends ConsumerStatefulWidget {
  const McExercise({
    required this.exercise,
    this.media = const <String, MediaRef>{},
    this.onContinue,
    super.key,
  });

  final Exercise exercise;
  final Map<String, MediaRef> media;
  final VoidCallback? onContinue;

  @override
  ConsumerState<McExercise> createState() => _McExerciseState();
}

class _McExerciseState extends ConsumerState<McExercise> {
  String? _selectedOptionId;

  @override
  Widget build(BuildContext context) {
    final AnswerState answer =
        ref.watch(answerControllerProvider(widget.exercise.id));
    final AnswerController controller =
        ref.read(answerControllerProvider(widget.exercise.id).notifier);
    final TextTheme textTheme = Theme.of(context).textTheme;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: <Widget>[
        LessonContent(
          markdown: widget.exercise.prompt,
          media: widget.media,
          style: textTheme.titleLarge?.copyWith(fontSize: 19, height: 1.4),
        ),
        const SizedBox(height: 16),
        for (final ExerciseOption option in widget.exercise.options)
          Padding(
            padding: const EdgeInsets.only(bottom: 11),
            child: _OptionRow(
              option: option,
              tone: _toneFor(option, answer),
              onTap: _isInteractive(answer)
                  ? () => setState(() => _selectedOptionId = option.id)
                  : null,
            ),
          ),
        const SizedBox(height: 6),
        _verdict(answer, controller),
      ],
    );
  }

  bool _isInteractive(AnswerState answer) =>
      !answer.isSubmitting && !answer.isAnswered;

  OptionTone _toneFor(ExerciseOption option, AnswerState answer) {
    final bool isSelected = option.id == _selectedOptionId;
    if (!answer.isAnswered) {
      return isSelected ? OptionTone.selected : OptionTone.idle;
    }
    if (isSelected) {
      return answer.isCorrect ? OptionTone.correct : OptionTone.wrong;
    }
    return OptionTone.muted;
  }

  Widget _verdict(AnswerState answer, AnswerController controller) {
    if (answer.isAnswered && answer.isCorrect) {
      return VerdictBar.correct(
        message: answer.result?.explanation,
        onContinue: widget.onContinue ?? () {},
      );
    }
    if (answer.isWrong) {
      return VerdictBar.wrong(
        message: answer.result?.feedback,
        onRetry: () {
          controller.retry();
          setState(() => _selectedOptionId = null);
        },
      );
    }
    return VerdictBar.unanswered(
      isSubmitting: answer.isSubmitting,
      canSubmit: _selectedOptionId != null,
      onSubmit: () => controller.submitMultipleChoice(_selectedOptionId!),
    );
  }
}

class _OptionRow extends StatelessWidget {
  const _OptionRow({
    required this.option,
    required this.tone,
    required this.onTap,
  });

  final ExerciseOption option;
  final OptionTone tone;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final _OptionStyle style = _styleFor(tone);

    return Opacity(
      opacity: style.opacity,
      child: Material(
        color: style.background,
        borderRadius: BorderRadius.circular(12),
        child: InkWell(
          key: Key('mc-option-${option.id}'),
          borderRadius: BorderRadius.circular(12),
          onTap: onTap,
          child: Container(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 15),
            decoration: BoxDecoration(
              borderRadius: BorderRadius.circular(12),
              border: Border.all(color: style.borderColor, width: 1.5),
            ),
            child: Row(
              children: <Widget>[
                _Marker(tone: tone),
                const SizedBox(width: 13),
                Expanded(
                  child: Text(
                    option.text,
                    style: textTheme.bodyLarge?.copyWith(
                      color: style.textColor,
                      fontWeight: style.textWeight,
                      height: 1.3,
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  _OptionStyle _styleFor(OptionTone tone) {
    switch (tone) {
      case OptionTone.idle:
        return const _OptionStyle(
          background: MateColors.white,
          borderColor: MateColors.hairline,
          textColor: MateColors.ink,
          textWeight: FontWeight.w500,
          opacity: 1,
        );
      case OptionTone.selected:
        return const _OptionStyle(
          background: MateColors.white,
          borderColor: MateColors.brandGreen,
          textColor: MateColors.ink,
          textWeight: FontWeight.w500,
          opacity: 1,
        );
      case OptionTone.correct:
        return const _OptionStyle(
          background: MateColors.brandGreenLight,
          borderColor: MateColors.brandGreen,
          textColor: MateColors.brandGreenDark,
          textWeight: FontWeight.w700,
          opacity: 1,
        );
      case OptionTone.wrong:
        return const _OptionStyle(
          background: MateColors.terracottaSurface,
          borderColor: MateColors.terracotta,
          textColor: MateColors.terracottaOnSurface,
          textWeight: FontWeight.w700,
          opacity: 1,
        );
      case OptionTone.muted:
        return const _OptionStyle(
          background: MateColors.white,
          borderColor: MateColors.hairline,
          textColor: MateColors.inkTertiary,
          textWeight: FontWeight.w500,
          opacity: 0.6,
        );
    }
  }
}

class _Marker extends StatelessWidget {
  const _Marker({required this.tone});

  final OptionTone tone;

  static const Color _idleRing = Color(0xFFD7D3CA);
  static const Color _mutedRing = Color(0xFFE2DED5);

  @override
  Widget build(BuildContext context) {
    switch (tone) {
      case OptionTone.idle:
        return _ring(color: _idleRing, width: 2);
      case OptionTone.selected:
        return _ring(color: MateColors.brandGreen, width: 6);
      case OptionTone.correct:
        return _filled(
          color: MateColors.brandGreen,
          icon: Icons.check,
        );
      case OptionTone.wrong:
        return _filled(
          color: MateColors.terracotta,
          icon: Icons.close,
        );
      case OptionTone.muted:
        return _ring(color: _mutedRing, width: 2);
    }
  }

  Widget _ring({required Color color, required double width}) {
    return Container(
      height: 22,
      width: 22,
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        border: Border.all(color: color, width: width),
      ),
    );
  }

  Widget _filled({required Color color, required IconData icon}) {
    return Container(
      height: 22,
      width: 22,
      decoration: BoxDecoration(color: color, shape: BoxShape.circle),
      child: Icon(icon, color: MateColors.white, size: 15),
    );
  }
}

@immutable
class _OptionStyle {
  const _OptionStyle({
    required this.background,
    required this.borderColor,
    required this.textColor,
    required this.textWeight,
    required this.opacity,
  });

  final Color background;
  final Color borderColor;
  final Color textColor;
  final FontWeight textWeight;
  final double opacity;
}
