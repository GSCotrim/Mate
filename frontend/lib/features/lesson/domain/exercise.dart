import 'package:flutter/foundation.dart';

import 'exercise_option.dart';

enum ExerciseType {
  multipleChoice,
  written;

  static const String _multipleChoiceLiteral = 'MULTIPLE_CHOICE';
  static const String _writtenLiteral = 'WRITTEN';

  static ExerciseType fromJson(String value) {
    switch (value) {
      case _multipleChoiceLiteral:
        return ExerciseType.multipleChoice;
      case _writtenLiteral:
        return ExerciseType.written;
      default:
        throw ArgumentError.value(value, 'value', 'Unknown exercise type');
    }
  }
}

@immutable
class Exercise {
  const Exercise({
    required this.id,
    required this.type,
    required this.prompt,
    this.options = const <ExerciseOption>[],
  });

  factory Exercise.fromJson(Map<String, dynamic> json) {
    final List<dynamic>? rawOptions = json['options'] as List<dynamic>?;
    return Exercise(
      id: json['id'] as String,
      type: ExerciseType.fromJson(json['type'] as String),
      prompt: json['prompt'] as String,
      options: rawOptions == null
          ? const <ExerciseOption>[]
          : rawOptions
              .map(
                (dynamic option) =>
                    ExerciseOption.fromJson(option as Map<String, dynamic>),
              )
              .toList(growable: false),
    );
  }

  final String id;
  final ExerciseType type;
  final String prompt;
  final List<ExerciseOption> options;

  @override
  bool operator ==(Object other) {
    return other is Exercise &&
        other.id == id &&
        other.type == type &&
        other.prompt == prompt &&
        listEquals(other.options, options);
  }

  @override
  int get hashCode =>
      Object.hash(id, type, prompt, Object.hashAll(options));
}
