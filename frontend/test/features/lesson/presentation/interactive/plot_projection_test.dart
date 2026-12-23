import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/axis_range.dart';
import 'package:mate/features/lesson/domain/interactive/plot_point.dart';
import 'package:mate/features/lesson/domain/interactive/plot_viewport.dart';
import 'package:mate/features/lesson/presentation/interactive/plot_projection.dart';

void main() {
  const PlotProjection projection = PlotProjection(
    viewport: PlotViewport(
      x: AxisRange(min: -6, max: 6),
      y: AxisRange(min: 0, max: 10),
    ),
    width: 300,
    height: 200,
  );

  test('the data corners map to the pixel corners with y inverted', () {
    expect(projection.toPixel(const PlotPoint(-6, 10)), const PlotPoint(0, 0));
    expect(projection.toPixel(const PlotPoint(6, 10)), const PlotPoint(300, 0));
    expect(projection.toPixel(const PlotPoint(-6, 0)), const PlotPoint(0, 200));
    expect(projection.toPixel(const PlotPoint(6, 0)), const PlotPoint(300, 200));
  });

  test('each axis is stretched independently', () {
    expect(projection.toPixel(const PlotPoint(0, 5)), const PlotPoint(150, 100));
    expect(projection.toPixel(const PlotPoint(3, 2.5)), const PlotPoint(225, 150));
  });

  test('points outside the viewport project outside the canvas', () {
    expect(projection.toPixel(const PlotPoint(12, 20)), const PlotPoint(450, -200));
  });
}
