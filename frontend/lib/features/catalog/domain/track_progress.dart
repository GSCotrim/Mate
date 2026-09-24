import 'package:flutter/foundation.dart';

@immutable
class TrackProgress {
  const TrackProgress({
    required this.completedLessons,
    required this.totalLessons,
    required this.lessonPercents,
  });

  factory TrackProgress.fromJson(Map<String, dynamic> json) {
    final List<dynamic> lessons =
        json['lessons'] as List<dynamic>? ?? <dynamic>[];
    final Map<String, int> lessonPercents = <String, int>{
      for (final dynamic entry in lessons)
        (entry as Map<String, dynamic>)['lessonId'] as String:
            entry['percent'] as int? ?? 0,
    };
    return TrackProgress(
      completedLessons: json['completedLessons'] as int,
      totalLessons: json['totalLessons'] as int,
      lessonPercents: lessonPercents,
    );
  }

  final int completedLessons;
  final int totalLessons;
  final Map<String, int> lessonPercents;

  int percentFor(String lessonId) => lessonPercents[lessonId] ?? 0;

  @override
  bool operator ==(Object other) {
    return other is TrackProgress &&
        other.completedLessons == completedLessons &&
        other.totalLessons == totalLessons &&
        mapEquals(other.lessonPercents, lessonPercents);
  }

  @override
  int get hashCode => Object.hash(
        completedLessons,
        totalLessons,
        Object.hashAllUnordered(
          lessonPercents.entries.map(
            (MapEntry<String, int> entry) =>
                Object.hash(entry.key, entry.value),
          ),
        ),
      );
}
