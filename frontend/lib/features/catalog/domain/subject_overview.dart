import 'package:flutter/foundation.dart';

import 'subject.dart';

@immutable
class SubjectOverview {
  const SubjectOverview({
    required this.subject,
    required this.trackCount,
    this.completedLessons,
    this.totalLessons,
  });

  final Subject subject;
  final int trackCount;
  final int? completedLessons;
  final int? totalLessons;

  bool get inProgress =>
      completedLessons != null &&
      totalLessons != null &&
      totalLessons! > 0 &&
      completedLessons! > 0;

  @override
  bool operator ==(Object other) {
    return other is SubjectOverview &&
        other.subject == subject &&
        other.trackCount == trackCount &&
        other.completedLessons == completedLessons &&
        other.totalLessons == totalLessons;
  }

  @override
  int get hashCode =>
      Object.hash(subject, trackCount, completedLessons, totalLessons);
}
