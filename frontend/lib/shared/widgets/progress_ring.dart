import 'package:flutter/material.dart';

import '../../core/theme/mate_colors.dart';
import '../../core/theme/mate_typography.dart';

class ProgressRing extends StatelessWidget {
  const ProgressRing({
    required this.value,
    required this.total,
    this.size = 52,
    this.strokeWidth = 4,
    this.color = MateColors.brandGreen,
    this.child,
    super.key,
  });

  final int value;
  final int total;
  final double size;
  final double strokeWidth;
  final Color color;
  final Widget? child;

  @override
  Widget build(BuildContext context) {
    final double fraction = total <= 0 ? 0 : (value / total).clamp(0.0, 1.0);
    return SizedBox(
      height: size,
      width: size,
      child: Stack(
        alignment: Alignment.center,
        children: <Widget>[
          SizedBox(
            height: size,
            width: size,
            child: CircularProgressIndicator(
              value: fraction,
              strokeWidth: strokeWidth,
              strokeCap: StrokeCap.round,
              backgroundColor: const Color(0x171A1A1A),
              valueColor: AlwaysStoppedAnimation<Color>(color),
            ),
          ),
          if (child != null) child!,
        ],
      ),
    );
  }
}

class MonogramRing extends StatelessWidget {
  const MonogramRing({
    required this.letter,
    required this.color,
    required this.value,
    required this.total,
    this.size = 52,
    super.key,
  });

  final String letter;
  final Color color;
  final int value;
  final int total;
  final double size;

  @override
  Widget build(BuildContext context) {
    return ProgressRing(
      value: value,
      total: total,
      size: size,
      color: color,
      child: Text(
        letter,
        style: MateTypography.wordmark(fontSize: size * 0.4, color: color)
            .copyWith(fontWeight: FontWeight.w400),
      ),
    );
  }
}
