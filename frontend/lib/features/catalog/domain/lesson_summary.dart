import 'package:flutter/foundation.dart';

@immutable
class LessonSummary {
  const LessonSummary({
    required this.id,
    required this.title,
    this.description,
    this.exerciseCount,
    this.estimatedMinutes,
    this.completedExercises,
    this.totalExercises,
  });

  factory LessonSummary.fromJson(Map<String, dynamic> json) {
    return LessonSummary(
      id: json['id'] as String,
      title: json['title'] as String,
      description: json['description'] as String?,
      exerciseCount: json['exerciseCount'] as int?,
      estimatedMinutes: json['estimatedMinutes'] as int?,
      completedExercises: json['completedExercises'] as int?,
      totalExercises: json['totalExercises'] as int?,
    );
  }

  final String id;
  final String title;
  final String? description;
  final int? exerciseCount;
  final int? estimatedMinutes;
  final int? completedExercises;
  final int? totalExercises;

  @override
  bool operator ==(Object other) {
    return other is LessonSummary &&
        other.id == id &&
        other.title == title &&
        other.description == description &&
        other.exerciseCount == exerciseCount &&
        other.estimatedMinutes == estimatedMinutes &&
        other.completedExercises == completedExercises &&
        other.totalExercises == totalExercises;
  }

  @override
  int get hashCode => Object.hash(
        id,
        title,
        description,
        exerciseCount,
        estimatedMinutes,
        completedExercises,
        totalExercises,
      );
}
