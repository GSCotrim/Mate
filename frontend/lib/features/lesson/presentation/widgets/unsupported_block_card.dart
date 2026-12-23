import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';
import 'lesson_continue_button.dart';

class UnsupportedBlockCard extends StatelessWidget {
  const UnsupportedBlockCard({
    required this.isLast,
    required this.completing,
    required this.onContinue,
    super.key,
  });

  final bool isLast;
  final bool completing;
  final VoidCallback onContinue;

  static const String _headline = 'Atualize o app para ver este conteúdo';
  static const String _body = 'Continue para seguir na aula.';
  static const EdgeInsets _bodyPadding = EdgeInsets.fromLTRB(22, 8, 22, 24);
  static const double _badgeDiameter = 76;
  static const double _badgeIconSize = 36;
  static const double _headlineSpacing = 18;
  static const double _bodySpacing = 8;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Column(
      children: <Widget>[
        Expanded(
          child: Padding(
            padding: _bodyPadding,
            child: Center(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: <Widget>[
                  Container(
                    height: _badgeDiameter,
                    width: _badgeDiameter,
                    decoration: const BoxDecoration(
                      color: MateColors.brandGreenLight,
                      shape: BoxShape.circle,
                    ),
                    child: const Icon(
                      Icons.system_update,
                      color: MateColors.brandGreen,
                      size: _badgeIconSize,
                    ),
                  ),
                  const SizedBox(height: _headlineSpacing),
                  Text(
                    _headline,
                    style: textTheme.headlineSmall,
                    textAlign: TextAlign.center,
                  ),
                  const SizedBox(height: _bodySpacing),
                  Text(
                    _body,
                    style: textTheme.bodyMedium,
                    textAlign: TextAlign.center,
                  ),
                ],
              ),
            ),
          ),
        ),
        LessonContinueButton(
          buttonKey: const Key('lesson-unsupported-continue'),
          isLast: isLast,
          completing: completing,
          onPressed: onContinue,
        ),
      ],
    );
  }
}
