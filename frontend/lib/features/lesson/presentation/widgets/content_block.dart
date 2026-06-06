import 'package:flutter/material.dart';

import '../../../../core/content/lesson_content.dart';
import '../../../../core/theme/mate_colors.dart';
import '../../domain/media_ref.dart';

class ContentBlockView extends StatelessWidget {
  const ContentBlockView({
    required this.markdown,
    this.media = const <String, MediaRef>{},
    super.key,
  });

  final String markdown;
  final Map<String, MediaRef> media;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: <Widget>[
        const _BlockTag(
          label: 'Conteúdo',
          background: MateColors.brandGreenLight,
          foreground: MateColors.brandGreenDark,
        ),
        const SizedBox(height: 12),
        LessonContent(markdown: markdown, media: media),
      ],
    );
  }
}

class _BlockTag extends StatelessWidget {
  const _BlockTag({
    required this.label,
    required this.background,
    required this.foreground,
  });

  final String label;
  final Color background;
  final Color foreground;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
      decoration: BoxDecoration(
        color: background,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Text(
        label.toUpperCase(),
        style: Theme.of(context).textTheme.labelSmall?.copyWith(
              color: foreground,
              letterSpacing: 0.4,
            ),
      ),
    );
  }
}
