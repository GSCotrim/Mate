import 'package:flutter/foundation.dart';

import 'lesson_block.dart';

@immutable
class FullLesson {
  const FullLesson({
    required this.id,
    required this.title,
    required this.blocks,
    this.description,
    this.summary = const <String>[],
  });

  factory FullLesson.fromJson(Map<String, dynamic> json) {
    final List<dynamic> rawBlocks =
        (json['blocks'] as List<dynamic>?) ?? <dynamic>[];
    final List<dynamic> rawSummary =
        (json['summary'] as List<dynamic>?) ?? <dynamic>[];
    return FullLesson(
      id: json['id'] as String,
      title: json['title'] as String,
      description: json['description'] as String?,
      summary: rawSummary.map((dynamic item) => item as String).toList(
            growable: false,
          ),
      blocks: rawBlocks
          .map(
            (dynamic block) =>
                LessonBlock.fromJson(block as Map<String, dynamic>),
          )
          .toList(growable: false),
    );
  }

  final String id;
  final String title;
  final String? description;
  final List<String> summary;
  final List<LessonBlock> blocks;

  int get exerciseCount =>
      blocks.whereType<ExerciseBlock>().length;

  @override
  bool operator ==(Object other) {
    return other is FullLesson &&
        other.id == id &&
        other.title == title &&
        other.description == description &&
        listEquals(other.summary, summary) &&
        listEquals(other.blocks, blocks);
  }

  @override
  int get hashCode => Object.hash(
        id,
        title,
        description,
        Object.hashAll(summary),
        Object.hashAll(blocks),
      );
}
