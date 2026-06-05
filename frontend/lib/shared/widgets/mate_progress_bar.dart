import 'package:flutter/material.dart';

import '../../core/theme/mate_colors.dart';

class MateProgressBar extends StatelessWidget {
  const MateProgressBar({
    required this.value,
    required this.total,
    this.color = MateColors.brandGreen,
    this.height = 8,
    super.key,
  });

  final int value;
  final int total;
  final Color color;
  final double height;

  @override
  Widget build(BuildContext context) {
    final double fraction = total <= 0 ? 0 : (value / total).clamp(0.0, 1.0);
    return ClipRRect(
      borderRadius: BorderRadius.circular(999),
      child: LinearProgressIndicator(
        value: fraction,
        minHeight: height,
        backgroundColor: const Color(0x121A1A1A),
        valueColor: AlwaysStoppedAnimation<Color>(color),
      ),
    );
  }
}
