import 'package:flutter/material.dart';

import '../../core/theme/mate_colors.dart';
import '../../core/theme/mate_typography.dart';

class MonogramChip extends StatelessWidget {
  const MonogramChip({
    required this.letter,
    required this.color,
    this.size = 30,
    super.key,
  });

  final String letter;
  final Color color;
  final double size;

  @override
  Widget build(BuildContext context) {
    return Container(
      height: size,
      width: size,
      alignment: Alignment.center,
      decoration: BoxDecoration(
        color: color,
        borderRadius: BorderRadius.circular(size * 0.3),
        boxShadow: <BoxShadow>[
          BoxShadow(
            color: color.withValues(alpha: 0.25),
            blurRadius: 12,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: Text(
        letter,
        style: MateTypography.wordmark(
          fontSize: size * 0.55,
          color: MateColors.white,
        ).copyWith(fontWeight: FontWeight.w400),
      ),
    );
  }
}
