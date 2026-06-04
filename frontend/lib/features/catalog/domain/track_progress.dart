import 'package:flutter/foundation.dart';

@immutable
class TrackProgress {
  const TrackProgress({
    required this.completedLessons,
    required this.totalLessons,
  });

  factory TrackProgress.fromJson(Map<String, dynamic> json) {
    return TrackProgress(
      completedLessons: json['completedLessons'] as int,
      totalLessons: json['totalLessons'] as int,
    );
  }

  final int completedLessons;
  final int totalLessons;

  @override
  bool operator ==(Object other) {
    return other is TrackProgress &&
        other.completedLessons == completedLessons &&
        other.totalLessons == totalLessons;
  }

  @override
  int get hashCode => Object.hash(completedLessons, totalLessons);
}
