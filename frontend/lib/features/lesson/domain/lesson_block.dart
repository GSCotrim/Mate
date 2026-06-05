import 'package:flutter/foundation.dart';

import 'exercise.dart';

sealed class LessonBlock {
  const LessonBlock();

  static const String contentType = 'CONTENT';
  static const String exerciseType = 'EXERCISE';

  factory LessonBlock.fromJson(Map<String, dynamic> json) {
    final String type = json['type'] as String;
    switch (type) {
      case contentType:
        return ContentBlock(
          contentMarkdown: json['contentMarkdown'] as String,
        );
      case exerciseType:
        return ExerciseBlock(
          exercise: Exercise.fromJson(json['exercise'] as Map<String, dynamic>),
        );
      default:
        throw ArgumentError.value(type, 'type', 'Unknown lesson block type');
    }
  }
}

@immutable
class ContentBlock extends LessonBlock {
  const ContentBlock({required this.contentMarkdown});

  final String contentMarkdown;

  @override
  bool operator ==(Object other) {
    return other is ContentBlock && other.contentMarkdown == contentMarkdown;
  }

  @override
  int get hashCode => contentMarkdown.hashCode;
}

@immutable
class ExerciseBlock extends LessonBlock {
  const ExerciseBlock({required this.exercise});

  final Exercise exercise;

  @override
  bool operator ==(Object other) {
    return other is ExerciseBlock && other.exercise == exercise;
  }

  @override
  int get hashCode => exercise.hashCode;
}
