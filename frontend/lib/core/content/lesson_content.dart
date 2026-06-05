import 'package:flutter/material.dart';
import 'package:gpt_markdown/gpt_markdown.dart';

import 'diagram_placeholder.dart';
import 'formula_card.dart';

class LessonContent extends StatelessWidget {
  const LessonContent({required this.markdown, this.style, super.key});

  final String markdown;
  final TextStyle? style;

  static final RegExp _fence =
      RegExp(r'```(formula|diagram)[^\n]*\n([\s\S]*?)```', multiLine: true);

  @override
  Widget build(BuildContext context) {
    final List<Widget> segments = <Widget>[];
    int cursor = 0;

    for (final RegExpMatch match in _fence.allMatches(markdown)) {
      _addProse(segments, markdown.substring(cursor, match.start));
      final String kind = match.group(1)!;
      final String body = match.group(2)!.trim();
      segments.add(
        kind == 'formula'
            ? FormulaCard(formula: body)
            : DiagramPlaceholder(caption: body),
      );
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

  void _addProse(List<Widget> segments, String raw) {
    final String text = raw.trim();
    if (text.isEmpty) {
      return;
    }
    segments.add(GptMarkdown(text, style: style));
  }
}
