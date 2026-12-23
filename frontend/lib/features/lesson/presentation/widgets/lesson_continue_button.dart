import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';

class LessonContinueButton extends StatelessWidget {
  const LessonContinueButton({
    required this.buttonKey,
    required this.isLast,
    required this.completing,
    required this.onPressed,
    super.key,
  });

  final Key buttonKey;
  final bool isLast;
  final bool completing;
  final VoidCallback onPressed;

  static const String _finishLabel = 'Concluir aula';
  static const String _continueLabel = 'Continuar';
  static const EdgeInsets _outerPadding = EdgeInsets.fromLTRB(22, 12, 22, 16);
  static const double _verticalPadding = 16;
  static const double _iconSize = 18;
  static const double _progressStrokeWidth = 2;

  @override
  Widget build(BuildContext context) {
    final bool busy = completing && isLast;
    return Padding(
      padding: _outerPadding,
      child: SizedBox(
        width: double.infinity,
        child: FilledButton.icon(
          key: buttonKey,
          onPressed: busy ? null : onPressed,
          icon: busy
              ? const SizedBox(
                  height: _iconSize,
                  width: _iconSize,
                  child: CircularProgressIndicator(
                    strokeWidth: _progressStrokeWidth,
                    color: MateColors.white,
                  ),
                )
              : Icon(
                  isLast ? Icons.check : Icons.arrow_forward,
                  size: _iconSize,
                ),
          label: Text(isLast ? _finishLabel : _continueLabel),
          style: FilledButton.styleFrom(
            backgroundColor: MateColors.brandGreen,
            foregroundColor: MateColors.white,
            padding: const EdgeInsets.symmetric(vertical: _verticalPadding),
          ),
        ),
      ),
    );
  }
}
