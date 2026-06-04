import 'package:flutter/foundation.dart';

@immutable
class ResumeTarget {
  const ResumeTarget({
    required this.subjectName,
    required this.trackTitle,
    required this.lessonId,
    required this.lessonTitle,
    required this.completedLessons,
    required this.totalLessons,
  });

  final String subjectName;
  final String trackTitle;
  final String lessonId;
  final String lessonTitle;
  final int completedLessons;
  final int totalLessons;

  @override
  bool operator ==(Object other) {
    return other is ResumeTarget &&
        other.subjectName == subjectName &&
        other.trackTitle == trackTitle &&
        other.lessonId == lessonId &&
        other.lessonTitle == lessonTitle &&
        other.completedLessons == completedLessons &&
        other.totalLessons == totalLessons;
  }

  @override
  int get hashCode => Object.hash(
        subjectName,
        trackTitle,
        lessonId,
        lessonTitle,
        completedLessons,
        totalLessons,
      );
}
