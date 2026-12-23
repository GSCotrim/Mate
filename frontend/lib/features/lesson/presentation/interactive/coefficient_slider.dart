import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';
import '../../domain/interactive/coefficient_range.dart';
import '../../domain/interactive/function_coefficient.dart';
import 'decimal_format.dart';

class CoefficientSlider extends StatelessWidget {
  const CoefficientSlider({
    required this.coefficient,
    required this.value,
    required this.onChanged,
    super.key,
  });

  final FunctionCoefficient coefficient;
  final double value;
  final ValueChanged<double> onChanged;

  static const String _semanticLabelPrefix = 'Coeficiente ';
  static const String _valueSeparator = ' = ';
  static const double _firstStepIndex = 0;

  @override
  Widget build(BuildContext context) {
    final CoefficientRange range = coefficient.range!;
    final int stepCount = range.stepCount;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: <Widget>[
        Text(
          '${coefficient.name}$_valueSeparator${formatDecimal(value)}',
          style: Theme.of(context).textTheme.titleMedium,
        ),
        MergeSemantics(
          child: Semantics(
            label: '$_semanticLabelPrefix${coefficient.name}',
            child: Slider(
              min: _firstStepIndex,
              max: stepCount.toDouble(),
              divisions: stepCount,
              value: range.stepIndexOf(value).toDouble(),
              activeColor: MateColors.brandGreen,
              semanticFormatterCallback: (double stepIndex) =>
                  formatDecimal(range.valueAt(stepIndex.round())),
              onChanged: (double stepIndex) =>
                  onChanged(range.valueAt(stepIndex.round())),
            ),
          ),
        ),
      ],
    );
  }
}
