import 'package:flutter/material.dart';

import '../../domain/interactive/function_coefficient.dart';
import '../../domain/interactive/interactive_spec.dart';
import 'coefficient_slider.dart';
import 'decimal_format.dart';
import 'function_plot.dart';

class FunctionExplorerView extends StatefulWidget {
  const FunctionExplorerView({required this.spec, super.key});

  final FunctionExplorerSpec spec;

  @override
  State<FunctionExplorerView> createState() => _FunctionExplorerViewState();
}

class _FunctionExplorerViewState extends State<FunctionExplorerView> {
  static const double _sectionSpacing = 16;
  static const String _contextualAlternates = 'calt';
  static const List<FontFeature> _literalGlyphs = <FontFeature>[
    FontFeature.disable(_contextualAlternates),
  ];

  late Map<String, double> _values;

  @override
  void initState() {
    super.initState();
    _values = <String, double>{
      for (final FunctionCoefficient coefficient in widget.spec.coefficients)
        coefficient.name: coefficient.value,
    };
  }

  void _setValue(String name, double value) {
    setState(() {
      _values = <String, double>{..._values, name: value};
    });
  }

  @override
  Widget build(BuildContext context) {
    final FunctionExplorerSpec spec = widget.spec;
    final String formula = spec.family.formula(_values, formatDecimal);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: <Widget>[
        Text(
          formula,
          key: const Key('function-explorer-formula'),
          style: Theme.of(context)
              .textTheme
              .headlineSmall
              ?.copyWith(fontFeatures: _literalGlyphs),
          textAlign: TextAlign.center,
        ),
        const SizedBox(height: _sectionSpacing),
        FunctionPlot(
          family: spec.family,
          coefficientValues: _values,
          viewport: spec.viewport,
          semanticLabel: formula,
        ),
        const SizedBox(height: _sectionSpacing),
        for (final FunctionCoefficient coefficient in spec.coefficients)
          if (coefficient.isAdjustable)
            CoefficientSlider(
              key: Key('coefficient-slider-${coefficient.name}'),
              coefficient: coefficient,
              value: _values[coefficient.name]!,
              onChanged: (double value) => _setValue(coefficient.name, value),
            ),
      ],
    );
  }
}
