import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/axis_range.dart';
import 'package:mate/features/lesson/domain/interactive/function_family.dart';
import 'package:mate/features/lesson/domain/interactive/function_sampler.dart';
import 'package:mate/features/lesson/domain/interactive/plot_point.dart';

void main() {
  const FunctionSampler sampler = FunctionSampler();
  const Map<String, double> coefficients = <String, double>{'a': 2, 'b': 1};

  test('sample returns sampleCount points from min to max inclusive', () {
    final List<PlotPoint> points = sampler.sample(
      FunctionFamily.linear,
      coefficients,
      const AxisRange(min: -6, max: 6),
    );

    expect(FunctionSampler.sampleCount, 61);
    expect(points, hasLength(61));
    expect(points.first, const PlotPoint(-6, -11));
    expect(points.last, const PlotPoint(6, 13));
  });

  test('samples are evenly spaced and evaluated with the family', () {
    final List<PlotPoint> points = sampler.sample(
      FunctionFamily.linear,
      coefficients,
      const AxisRange(min: 0, max: 0.3),
    );

    expect(points.first.x, 0);
    expect(points.last.x, 0.3);
    expect(points[30].x, closeTo(0.15, 1e-12));
    expect(points[30].y, closeTo(1.3, 1e-12));
    for (int index = 1; index < points.length; index++) {
      expect(points[index].x - points[index - 1].x, closeTo(0.005, 1e-12));
    }
  });
}
