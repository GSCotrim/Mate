import 'axis_range.dart';
import 'function_family.dart';
import 'plot_point.dart';

class FunctionSampler {
  const FunctionSampler();

  static const int sampleCount = 61;

  List<PlotPoint> sample(
    FunctionFamily family,
    Map<String, double> coefficientValues,
    AxisRange xRange,
  ) {
    const int lastIndex = sampleCount - 1;
    return List<PlotPoint>.generate(
      sampleCount,
      (int index) {
        final double fraction = index / lastIndex;
        final double x = xRange.min * (1 - fraction) + xRange.max * fraction;
        return PlotPoint(x, family.evaluate(coefficientValues, x));
      },
      growable: false,
    );
  }
}
