import 'package:flutter/foundation.dart';

import 'track.dart';

@immutable
class TrackOverview {
  const TrackOverview({
    required this.track,
    required this.completedLessons,
    required this.totalLessons,
  });

  final Track track;
  final int completedLessons;
  final int totalLessons;

  bool get started => completedLessons > 0;

  @override
  bool operator ==(Object other) {
    return other is TrackOverview &&
        other.track == track &&
        other.completedLessons == completedLessons &&
        other.totalLessons == totalLessons;
  }

  @override
  int get hashCode => Object.hash(track, completedLessons, totalLessons);
}
