import 'package:flutter/foundation.dart';

@immutable
class LessonPosition {
  const LessonPosition({
    required this.resumeBlockId,
    required this.blocksReached,
    required this.totalBlocks,
    required this.percent,
  });

  const LessonPosition.notStarted()
      : resumeBlockId = null,
        blocksReached = 0,
        totalBlocks = 0,
        percent = 0;

  factory LessonPosition.fromJson(Map<String, dynamic> json) {
    return LessonPosition(
      resumeBlockId: json['resumeBlockId'] as String?,
      blocksReached: json['blocksReached'] as int? ?? 0,
      totalBlocks: json['totalBlocks'] as int? ?? 0,
      percent: json['percent'] as int? ?? 0,
    );
  }

  final String? resumeBlockId;
  final int blocksReached;
  final int totalBlocks;
  final int percent;

  @override
  bool operator ==(Object other) {
    return other is LessonPosition &&
        other.resumeBlockId == resumeBlockId &&
        other.blocksReached == blocksReached &&
        other.totalBlocks == totalBlocks &&
        other.percent == percent;
  }

  @override
  int get hashCode =>
      Object.hash(resumeBlockId, blocksReached, totalBlocks, percent);
}
