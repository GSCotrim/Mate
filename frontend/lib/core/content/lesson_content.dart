import 'package:flutter/material.dart';
import 'package:gpt_markdown/gpt_markdown.dart';

class LessonContent extends StatelessWidget {
  const LessonContent({required this.markdown, this.style, super.key});

  final String markdown;
  final TextStyle? style;

  @override
  Widget build(BuildContext context) {
    return GptMarkdown(markdown, style: style);
  }
}
