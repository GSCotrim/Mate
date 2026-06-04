import 'package:flutter/foundation.dart';

@immutable
class AnswerResult {
  const AnswerResult({
    required this.correct,
    this.feedback,
    this.explanation,
  });

  factory AnswerResult.fromJson(Map<String, dynamic> json) {
    return AnswerResult(
      correct: json['correct'] as bool,
      feedback: json['feedback'] as String?,
      explanation: json['explanation'] as String?,
    );
  }

  final bool correct;
  final String? feedback;
  final String? explanation;

  @override
  bool operator ==(Object other) {
    return other is AnswerResult &&
        other.correct == correct &&
        other.feedback == feedback &&
        other.explanation == explanation;
  }

  @override
  int get hashCode => Object.hash(correct, feedback, explanation);
}
