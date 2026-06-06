import 'package:flutter/foundation.dart';

@immutable
class LessonSummary {
  const LessonSummary({
    required this.id,
    required this.title,
    this.description,
    this.exerciseCount = 0,
    this.estimatedMinutes = 0,
  });

  factory LessonSummary.fromJson(Map<String, dynamic> json) {
    return LessonSummary(
      id: json['id'] as String,
      title: json['title'] as String,
      description: json['description'] as String?,
      exerciseCount: json['exerciseCount'] as int? ?? 0,
      estimatedMinutes: json['estimatedMinutes'] as int? ?? 0,
    );
  }

  final String id;
  final String title;
  final String? description;
  final int exerciseCount;
  final int estimatedMinutes;

  @override
  bool operator ==(Object other) {
    return other is LessonSummary &&
        other.id == id &&
        other.title == title &&
        other.description == description &&
        other.exerciseCount == exerciseCount &&
        other.estimatedMinutes == estimatedMinutes;
  }

  @override
  int get hashCode => Object.hash(
        id,
        title,
        description,
        exerciseCount,
        estimatedMinutes,
      );
}
