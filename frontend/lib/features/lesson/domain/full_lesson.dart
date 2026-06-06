import 'package:flutter/foundation.dart';

import 'lesson_block.dart';
import 'media_ref.dart';

@immutable
class FullLesson {
  const FullLesson({
    required this.id,
    required this.title,
    required this.blocks,
    this.description,
    this.tags = const <String>[],
    this.summary = const <String>[],
    this.media = const <String, MediaRef>{},
  });

  factory FullLesson.fromJson(Map<String, dynamic> json) {
    final List<dynamic> rawBlocks =
        (json['blocks'] as List<dynamic>?) ?? <dynamic>[];
    final List<dynamic> rawTags =
        (json['tags'] as List<dynamic>?) ?? <dynamic>[];
    final List<dynamic> rawSummary =
        (json['summary'] as List<dynamic>?) ?? <dynamic>[];
    final List<dynamic> rawMedia =
        (json['media'] as List<dynamic>?) ?? <dynamic>[];
    return FullLesson(
      id: json['id'] as String,
      title: json['title'] as String,
      description: json['description'] as String?,
      tags: rawTags.map((dynamic item) => item as String).toList(
            growable: false,
          ),
      summary: rawSummary.map((dynamic item) => item as String).toList(
            growable: false,
          ),
      media: <String, MediaRef>{
        for (final dynamic item in rawMedia)
          (item as Map<String, dynamic>)['key'] as String:
              MediaRef.fromJson(item),
      },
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
  final List<String> tags;
  final List<String> summary;
  final Map<String, MediaRef> media;
  final List<LessonBlock> blocks;

  int get exerciseCount =>
      blocks.whereType<ExerciseBlock>().length;

  @override
  bool operator ==(Object other) {
    return other is FullLesson &&
        other.id == id &&
        other.title == title &&
        other.description == description &&
        listEquals(other.tags, tags) &&
        listEquals(other.summary, summary) &&
        mapEquals(other.media, media) &&
        listEquals(other.blocks, blocks);
  }

  @override
  int get hashCode => Object.hash(
        id,
        title,
        description,
        Object.hashAll(tags),
        Object.hashAll(summary),
        Object.hashAll(media.entries),
        Object.hashAll(blocks),
      );
}
