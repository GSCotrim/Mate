import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/axis_range.dart';
import 'package:mate/features/lesson/domain/interactive/function_family.dart';
import 'package:mate/features/lesson/domain/interactive/function_sampler.dart';
import 'package:mate/features/lesson/domain/interactive/plot_point.dart';
import 'package:mate/features/lesson/domain/interactive/plot_viewport.dart';
import 'package:mate/features/lesson/presentation/interactive/function_plot.dart';
import 'package:mate/features/lesson/presentation/interactive/function_plot_painter.dart';

import '../../interactive_samples.dart';

FunctionPlotPainter _painterOf(WidgetTester tester) {
  final CustomPaint customPaint = tester.widget<CustomPaint>(
    find.descendant(
      of: find.byType(FunctionPlot),
      matching: find.byType(CustomPaint),
    ),
  );
  return customPaint.painter! as FunctionPlotPainter;
}

Widget _plot(Map<String, double> values, {PlotViewport viewport = sampleViewport}) {
  return MaterialApp(
    home: Scaffold(
      body: Center(
        child: SizedBox(
          width: 300,
          child: FunctionPlot(
            family: FunctionFamily.linear,
            coefficientValues: values,
            viewport: viewport,
            semanticLabel: 'f(x) = 2x + 1',
          ),
        ),
      ),
    ),
  );
}

void main() {
  testWidgets('hands samples, ticks and viewport to the painter',
      (WidgetTester tester) async {
    await tester.pumpWidget(_plot(const <String, double>{'a': 2, 'b': 1}));

    final FunctionPlotPainter painter = _painterOf(tester);
    expect(painter.points, hasLength(FunctionSampler.sampleCount));
    expect(painter.points.first, const PlotPoint(-6, -11));
    expect(painter.points.last, const PlotPoint(6, 13));
    expect(painter.xTicks, <double>[-6, -4, -2, 0, 2, 4, 6]);
    expect(painter.yTicks, <double>[-6, -4, -2, 0, 2, 4, 6]);
    expect(painter.viewport, sampleViewport);
  });

  testWidgets('is square at the available width and paints without error',
      (WidgetTester tester) async {
    await tester.pumpWidget(_plot(const <String, double>{'a': 2, 'b': 1}));

    expect(tester.getSize(find.byType(FunctionPlot)), const Size(300, 300));
    expect(
      find.descendant(
        of: find.byType(FunctionPlot),
        matching: find.byType(RepaintBoundary),
      ),
      findsOneWidget,
    );
    expect(tester.takeException(), isNull);
  });

  testWidgets('a function entirely outside the viewport still paints',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _plot(
        const <String, double>{'a': 0, 'b': 500},
        viewport: const PlotViewport(
          x: AxisRange(min: 1, max: 5),
          y: AxisRange(min: 1, max: 5),
        ),
      ),
    );

    expect(tester.takeException(), isNull);
  });

  testWidgets('exposes the formula as its semantic label',
      (WidgetTester tester) async {
    final SemanticsHandle handle = tester.ensureSemantics();
    await tester.pumpWidget(_plot(const <String, double>{'a': 2, 'b': 1}));

    expect(find.bySemanticsLabel('f(x) = 2x + 1'), findsOneWidget);
    handle.dispose();
  });

  test('shouldRepaint compares the fields', () {
    const List<PlotPoint> points = <PlotPoint>[PlotPoint(0, 0), PlotPoint(1, 1)];
    const FunctionPlotPainter painter = FunctionPlotPainter(
      points: points,
      xTicks: <double>[0, 1],
      yTicks: <double>[0, 1],
      viewport: sampleViewport,
    );
    final FunctionPlotPainter same = FunctionPlotPainter(
      points: List<PlotPoint>.of(points),
      xTicks: const <double>[0, 1],
      yTicks: const <double>[0, 1],
      viewport: sampleViewport,
    );
    const FunctionPlotPainter moved = FunctionPlotPainter(
      points: <PlotPoint>[PlotPoint(0, 0), PlotPoint(1, 2)],
      xTicks: <double>[0, 1],
      yTicks: <double>[0, 1],
      viewport: sampleViewport,
    );

    expect(same.shouldRepaint(painter), isFalse);
    expect(moved.shouldRepaint(painter), isTrue);
  });
}
