import 'package:flutter/foundation.dart';

import 'lesson_block.dart';

@immutable
class FullLesson {
  const FullLesson({
    required this.id,
    required this.title,
    required this.blocks,
    this.description,
  });

  factory FullLesson.fromJson(Map<String, dynamic> json) {
    final List<dynamic> rawBlocks =
        (json['blocks'] as List<dynamic>?) ?? <dynamic>[];
    return FullLesson(
      id: json['id'] as String,
      title: json['title'] as String,
      description: json['description'] as String?,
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
  final List<LessonBlock> blocks;

  @override
  bool operator ==(Object other) {
    return other is FullLesson &&
        other.id == id &&
        other.title == title &&
        other.description == description &&
        listEquals(other.blocks, blocks);
  }

  @override
  int get hashCode =>
      Object.hash(id, title, description, Object.hashAll(blocks));
}
