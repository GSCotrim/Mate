import 'package:flutter/material.dart';
import 'package:gpt_markdown/gpt_markdown.dart';

import '../../features/lesson/domain/media_ref.dart';
import 'diagram_placeholder.dart';
import 'formula_card.dart';
import 'media_view.dart';

class LessonContent extends StatelessWidget {
  const LessonContent({
    required this.markdown,
    this.media = const <String, MediaRef>{},
    this.style,
    super.key,
  });

  final String markdown;
  final Map<String, MediaRef> media;
  final TextStyle? style;

  static const String _mediaScheme = 'mate-media:';

  static final RegExp _fence =
      RegExp(r'```(formula|diagram)[^\n]*\n([\s\S]*?)```', multiLine: true);

  static final RegExp _mediaImage =
      RegExp(r'!\[([^\]]*)\]\(mate-media:([^)\s]+)\)');

  @override
  Widget build(BuildContext context) {
    final List<Widget> segments = <Widget>[];
    int cursor = 0;

    for (final RegExpMatch match in _blockMatches()) {
      _addProse(segments, markdown.substring(cursor, match.start));
      segments.add(_segmentFor(match));
      cursor = match.end;
    }
    _addProse(segments, markdown.substring(cursor));

    if (segments.length == 1) {
      return segments.first;
    }
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: segments,
    );
  }

  List<RegExpMatch> _blockMatches() {
    final List<RegExpMatch> matches = <RegExpMatch>[
      ..._fence.allMatches(markdown),
      ..._mediaImage.allMatches(markdown),
    ];
    matches.sort((RegExpMatch a, RegExpMatch b) => a.start.compareTo(b.start));
    return matches;
  }

  Widget _segmentFor(RegExpMatch match) {
    if (match.pattern == _mediaImage) {
      final String altText = match.group(1) ?? '';
      final String key = match.group(2)!;
      return _mediaSegment(key: key, fallbackCaption: altText);
    }
    final String kind = match.group(1)!;
    final String body = match.group(2)!.trim();
    if (kind == 'formula') {
      return FormulaCard(formula: body);
    }
    return _diagramSegment(body);
  }

  Widget _diagramSegment(String body) {
    if (body.startsWith(_mediaScheme)) {
      final String key = body.substring(_mediaScheme.length).trim();
      return _mediaSegment(key: key, fallbackCaption: '');
    }
    return DiagramPlaceholder(caption: body);
  }

  Widget _mediaSegment({required String key, required String fallbackCaption}) {
    final MediaRef? ref = media[key];
    if (ref == null) {
      return DiagramPlaceholder(caption: fallbackCaption);
    }
    return MediaView(
      media: MediaViewModel(
        key: ref.key,
        url: ref.url,
        contentType: ref.contentType,
        altText: ref.altText,
        width: ref.width,
        height: ref.height,
      ),
    );
  }

  void _addProse(List<Widget> segments, String raw) {
    final String text = raw.trim();
    if (text.isEmpty) {
      return;
    }
    segments.add(GptMarkdown(text, style: style));
  }
}
