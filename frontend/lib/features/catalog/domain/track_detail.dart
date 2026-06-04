import 'package:flutter/foundation.dart';

import 'lesson_summary.dart';

@immutable
class TrackDetail {
  const TrackDetail({
    required this.id,
    required this.title,
    required this.lessons,
    this.description,
  });

  factory TrackDetail.fromJson(Map<String, dynamic> json) {
    final List<dynamic> rawLessons =
        (json['lessons'] as List<dynamic>?) ?? <dynamic>[];
    return TrackDetail(
      id: json['id'] as String,
      title: json['title'] as String,
      description: json['description'] as String?,
      lessons: rawLessons
          .map(
            (dynamic lesson) =>
                LessonSummary.fromJson(lesson as Map<String, dynamic>),
          )
          .toList(growable: false),
    );
  }

  final String id;
  final String title;
  final String? description;
  final List<LessonSummary> lessons;

  @override
  bool operator ==(Object other) {
    return other is TrackDetail &&
        other.id == id &&
        other.title == title &&
        other.description == description &&
        listEquals(other.lessons, lessons);
  }

  @override
  int get hashCode =>
      Object.hash(id, title, description, Object.hashAll(lessons));
}
