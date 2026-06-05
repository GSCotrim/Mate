import 'package:flutter/material.dart';

import '../theme/mate_colors.dart';
import '../theme/mate_typography.dart';

class FormulaCard extends StatelessWidget {
  const FormulaCard({required this.formula, super.key});

  final String formula;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      margin: const EdgeInsets.symmetric(vertical: 6),
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 20),
      decoration: BoxDecoration(
        color: MateColors.brandGreenLight,
        borderRadius: BorderRadius.circular(14),
      ),
      child: Text(
        formula,
        textAlign: TextAlign.center,
        style: MateTypography.wordmark(
          fontSize: 22,
          color: MateColors.brandGreenDark,
        ).copyWith(letterSpacing: 0.3),
      ),
    );
  }
}
