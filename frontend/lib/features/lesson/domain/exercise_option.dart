import 'package:flutter/foundation.dart';

@immutable
class ExerciseOption {
  const ExerciseOption({required this.id, required this.text});

  factory ExerciseOption.fromJson(Map<String, dynamic> json) {
    return ExerciseOption(
      id: json['id'] as String,
      text: json['text'] as String,
    );
  }

  final String id;
  final String text;

  @override
  bool operator ==(Object other) {
    return other is ExerciseOption && other.id == id && other.text == text;
  }

  @override
  int get hashCode => Object.hash(id, text);
}
