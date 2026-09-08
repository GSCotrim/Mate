import 'package:flutter/foundation.dart';

import 'exercise.dart';

sealed class LessonBlock {
  const LessonBlock({required this.id});

  final String id;

  static const String contentType = 'CONTENT';
  static const String exerciseType = 'EXERCISE';
  static const String exercisePlaceholderType = 'EXERCISE_PLACEHOLDER';

  factory LessonBlock.fromJson(Map<String, dynamic> json) {
    final String id = json['id'] as String;
    final String type = json['type'] as String;
    switch (type) {
      case contentType:
        return ContentBlock(
          id: id,
          contentMarkdown: json['contentMarkdown'] as String,
        );
      case exerciseType:
        return ExerciseBlock(
          id: id,
          exercise: Exercise.fromJson(json['exercise'] as Map<String, dynamic>),
        );
      case exercisePlaceholderType:
        return ExercisePlaceholderBlock(id: id);
      default:
        throw ArgumentError.value(type, 'type', 'Unknown lesson block type');
    }
  }
}

@immutable
class ContentBlock extends LessonBlock {
  const ContentBlock({required super.id, required this.contentMarkdown});

  final String contentMarkdown;

  @override
  bool operator ==(Object other) {
    return other is ContentBlock &&
        other.id == id &&
        other.contentMarkdown == contentMarkdown;
  }

  @override
  int get hashCode => Object.hash(id, contentMarkdown);
}

@immutable
class ExerciseBlock extends LessonBlock {
  const ExerciseBlock({required super.id, required this.exercise});

  final Exercise exercise;

  @override
  bool operator ==(Object other) {
    return other is ExerciseBlock &&
        other.id == id &&
        other.exercise == exercise;
  }

  @override
  int get hashCode => Object.hash(id, exercise);
}

@immutable
class ExercisePlaceholderBlock extends LessonBlock {
  const ExercisePlaceholderBlock({required super.id});

  @override
  bool operator ==(Object other) {
    return other is ExercisePlaceholderBlock && other.id == id;
  }

  @override
  int get hashCode => id.hashCode;
}
