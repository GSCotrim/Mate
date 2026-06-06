import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';
import '../../domain/exercise.dart';
import '../../domain/media_ref.dart';
import 'mc_exercise.dart';
import 'written_exercise.dart';

class ExerciseBlockView extends StatelessWidget {
  const ExerciseBlockView({
    required this.exercise,
    this.media = const <String, MediaRef>{},
    this.onContinue,
    super.key,
  });

  final Exercise exercise;
  final Map<String, MediaRef> media;
  final VoidCallback? onContinue;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: <Widget>[
        const _ExerciseTag(),
        const SizedBox(height: 12),
        switch (exercise.type) {
          ExerciseType.multipleChoice =>
            McExercise(exercise: exercise, media: media, onContinue: onContinue),
          ExerciseType.written => WrittenExercise(
              exercise: exercise,
              media: media,
              onContinue: onContinue,
            ),
        },
      ],
    );
  }
}

class _ExerciseTag extends StatelessWidget {
  const _ExerciseTag();

  static const Color _background = Color(0xFFFEF9E7);

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
      decoration: BoxDecoration(
        color: _background,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Text(
        'EXERCÍCIO',
        style: Theme.of(context).textTheme.labelSmall?.copyWith(
              color: MateColors.goldOnSurface,
              letterSpacing: 0.4,
            ),
      ),
    );
  }
}
