import 'package:mate/features/lesson/domain/interactive/axis_range.dart';
import 'package:mate/features/lesson/domain/interactive/coefficient_range.dart';
import 'package:mate/features/lesson/domain/interactive/function_coefficient.dart';
import 'package:mate/features/lesson/domain/interactive/function_family.dart';
import 'package:mate/features/lesson/domain/interactive/interactive_spec.dart';
import 'package:mate/features/lesson/domain/interactive/plot_viewport.dart';

const PlotViewport sampleViewport = PlotViewport(
  x: AxisRange(min: -6, max: 6),
  y: AxisRange(min: -6, max: 6),
);

const FunctionCoefficient adjustableSlope = FunctionCoefficient(
  name: 'a',
  value: 1,
  range: CoefficientRange(min: -3, max: 3, step: 0.5),
);

const FunctionCoefficient adjustableIntercept = FunctionCoefficient(
  name: 'b',
  value: 0,
  range: CoefficientRange(min: -4, max: 4, step: 1),
);

const FunctionCoefficient fixedIntercept =
    FunctionCoefficient(name: 'b', value: 0);

const FunctionExplorerSpec slopeExplorerSpec = FunctionExplorerSpec(
  family: FunctionFamily.linear,
  coefficients: <FunctionCoefficient>[adjustableSlope, fixedIntercept],
  viewport: sampleViewport,
);

const FunctionExplorerSpec twoSliderExplorerSpec = FunctionExplorerSpec(
  family: FunctionFamily.linear,
  coefficients: <FunctionCoefficient>[adjustableSlope, adjustableIntercept],
  viewport: sampleViewport,
);

Map<String, dynamic> slopeExplorerJson() => <String, dynamic>{
      'kind': 'FUNCTION_EXPLORER',
      'prompt': 'Arraste o controle.',
      'parameters': <String, dynamic>{
        'family': 'LINEAR',
        'coefficients': <String, dynamic>{
          'a': <String, dynamic>{
            'value': 1.0,
            'range': <String, dynamic>{'min': -3.0, 'max': 3.0, 'step': 0.5},
          },
          'b': <String, dynamic>{'value': 0.0, 'range': null},
        },
        'viewport': <String, dynamic>{
          'x': <String, dynamic>{'min': -6.0, 'max': 6.0},
          'y': <String, dynamic>{'min': -6.0, 'max': 6.0},
        },
      },
    };
