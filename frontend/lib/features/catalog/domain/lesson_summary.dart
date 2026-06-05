import 'package:flutter/foundation.dart';

@immutable
class LessonSummary {
  const LessonSummary({
    required this.id,
    required this.title,
  });

  factory LessonSummary.fromJson(Map<String, dynamic> json) {
    return LessonSummary(
      id: json['id'] as String,
      title: json['title'] as String,
    );
  }

  final String id;
  final String title;

  @override
  bool operator ==(Object other) {
    return other is LessonSummary && other.id == id && other.title == title;
  }

  @override
  int get hashCode => Object.hash(id, title);
}
