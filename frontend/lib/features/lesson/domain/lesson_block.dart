import 'package:flutter/foundation.dart';

import 'exercise.dart';
import 'unsupported_block_cause.dart';

sealed class LessonBlock {
  const LessonBlock({required this.id});

  final String id;

  static const String contentType = 'CONTENT';
  static const String exerciseType = 'EXERCISE';
  static const String exercisePlaceholderType = 'EXERCISE_PLACEHOLDER';

  factory LessonBlock.fromJson(Map<String, dynamic> json) {
    final String id = json['id'] as String;
    final Object? type = json['type'];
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
        return UnsupportedBlock(
          id: id,
          cause: UnsupportedBlockCause.unrecognised,
        );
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

@immutable
class UnsupportedBlock extends LessonBlock {
  const UnsupportedBlock({required super.id, required this.cause});

  final UnsupportedBlockCause cause;

  @override
  bool operator ==(Object other) {
    return other is UnsupportedBlock && other.id == id && other.cause == cause;
  }

  @override
  int get hashCode => Object.hash(id, cause);
}
