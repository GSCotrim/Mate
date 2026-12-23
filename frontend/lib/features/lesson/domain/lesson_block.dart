import 'package:flutter/foundation.dart';

import 'exercise.dart';
import 'interactive/interactive_spec.dart';
import 'interactive/interactive_spec_reading.dart';
import 'unsupported_block_cause.dart';

sealed class LessonBlock {
  const LessonBlock({required this.id});

  final String id;

  static const String contentType = 'CONTENT';
  static const String exerciseType = 'EXERCISE';
  static const String exercisePlaceholderType = 'EXERCISE_PLACEHOLDER';
  static const String interactiveType = 'INTERACTIVE';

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
      case interactiveType:
        return _interactiveOrUnsupported(id, json['interactive']);
      default:
        return UnsupportedBlock(
          id: id,
          cause: UnsupportedBlockCause.unrecognised,
        );
    }
  }

  static LessonBlock _interactiveOrUnsupported(String id, Object? interactive) {
    final InteractiveSpecReading reading = InteractiveSpec.read(interactive);
    final InteractiveSpec? spec = reading.spec;
    if (spec != null && interactive is Map<Object?, Object?>) {
      final Object? prompt = interactive['prompt'];
      if (prompt == null || prompt is String) {
        return InteractiveBlock(id: id, prompt: prompt as String?, spec: spec);
      }
    }
    return UnsupportedBlock(
      id: id,
      cause: reading.isRecognised
          ? UnsupportedBlockCause.malformedSpec
          : UnsupportedBlockCause.unrecognised,
    );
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
class InteractiveBlock extends LessonBlock {
  const InteractiveBlock({required super.id, required this.spec, this.prompt});

  final String? prompt;
  final InteractiveSpec spec;

  @override
  bool operator ==(Object other) {
    return other is InteractiveBlock &&
        other.id == id &&
        other.prompt == prompt &&
        other.spec == spec;
  }

  @override
  int get hashCode => Object.hash(id, prompt, spec);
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
