import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/content/lesson_content.dart';
import '../../../../core/theme/mate_colors.dart';
import '../../domain/exercise.dart';
import '../../domain/media_ref.dart';
import '../answer_state.dart';
import '../lesson_providers.dart';
import 'verdict_bar.dart';

class WrittenExercise extends ConsumerStatefulWidget {
  const WrittenExercise({
    required this.exercise,
    this.media = const <String, MediaRef>{},
    this.onContinue,
    super.key,
  });

  final Exercise exercise;
  final Map<String, MediaRef> media;
  final VoidCallback? onContinue;

  @override
  ConsumerState<WrittenExercise> createState() => _WrittenExerciseState();
}

class _WrittenExerciseState extends ConsumerState<WrittenExercise> {
  final TextEditingController _textController = TextEditingController();

  @override
  void dispose() {
    _textController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final AnswerState answer =
        ref.watch(answerControllerProvider(widget.exercise.id));
    final AnswerController controller =
        ref.read(answerControllerProvider(widget.exercise.id).notifier);
    final TextTheme textTheme = Theme.of(context).textTheme;
    final bool isEditable = !answer.isSubmitting && !answer.isAnswered;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: <Widget>[
        LessonContent(
          markdown: widget.exercise.prompt,
          media: widget.media,
          style: textTheme.titleLarge?.copyWith(fontSize: 19, height: 1.4),
        ),
        const SizedBox(height: 16),
        TextField(
          key: const Key('written-input'),
          controller: _textController,
          enabled: isEditable,
          minLines: 3,
          maxLines: 6,
          onChanged: (_) => setState(() {}),
          decoration: InputDecoration(
            hintText: 'Escreva sua resposta…',
            filled: true,
            fillColor: MateColors.white,
            contentPadding: const EdgeInsets.all(16),
            enabledBorder: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: const BorderSide(color: MateColors.hairline),
            ),
            focusedBorder: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide:
                  const BorderSide(color: MateColors.brandGreen, width: 1.5),
            ),
            disabledBorder: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: const BorderSide(color: MateColors.hairline),
            ),
          ),
        ),
        const SizedBox(height: 10),
        _verdict(answer, controller),
      ],
    );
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
        onRetry: controller.retry,
      );
    }
    return VerdictBar.unanswered(
      isSubmitting: answer.isSubmitting,
      canSubmit: _textController.text.trim().isNotEmpty,
      onSubmit: () =>
          controller.submitWritten(_textController.text.trim()),
    );
  }
}
