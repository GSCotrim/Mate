import 'package:flutter/foundation.dart';

@immutable
class ProfileStats {
  const ProfileStats({
    required this.completedLessons,
    required this.activeTracks,
  });

  final int completedLessons;
  final int activeTracks;

  @override
  bool operator ==(Object other) {
    return other is ProfileStats &&
        other.completedLessons == completedLessons &&
        other.activeTracks == activeTracks;
  }

  @override
  int get hashCode => Object.hash(completedLessons, activeTracks);
}
