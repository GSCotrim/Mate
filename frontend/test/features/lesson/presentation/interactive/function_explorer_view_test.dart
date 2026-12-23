import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/interactive_spec.dart';
import 'package:mate/features/lesson/domain/interactive/plot_point.dart';
import 'package:mate/features/lesson/presentation/interactive/function_explorer_view.dart';
import 'package:mate/features/lesson/presentation/interactive/function_plot.dart';
import 'package:mate/features/lesson/presentation/interactive/function_plot_painter.dart';

import '../../interactive_samples.dart';

Widget _view(FunctionExplorerSpec spec) {
  return MaterialApp(
    home: Scaffold(
      body: SingleChildScrollView(child: FunctionExplorerView(spec: spec)),
    ),
  );
}

List<PlotPoint> _plottedPoints(WidgetTester tester) {
  final CustomPaint customPaint = tester.widget<CustomPaint>(
    find.descendant(
      of: find.byType(FunctionPlot),
      matching: find.byType(CustomPaint),
    ),
  );
  return (customPaint.painter! as FunctionPlotPainter).points;
}

String _formula(WidgetTester tester) {
  return tester
      .widget<Text>(find.byKey(const Key('function-explorer-formula')))
      .data!;
}

void main() {
  testWidgets('draws the formula without contextual alternates, so a font '
      'cannot swap the variable after a number for another glyph',
      (WidgetTester tester) async {
    await tester.pumpWidget(_view(slopeExplorerSpec));

    final Text formula = tester.widget<Text>(
      find.byKey(const Key('function-explorer-formula')),
    );

    expect(
      formula.style!.fontFeatures,
      contains(const FontFeature.disable('calt')),
    );
  });

  testWidgets('shows the initial formula and one slider per adjustable '
      'coefficient', (WidgetTester tester) async {
    await tester.pumpWidget(_view(twoSliderExplorerSpec));

    expect(_formula(tester), 'f(x) = x');
    expect(find.byType(Slider), findsNWidgets(2));
    expect(find.byKey(const Key('coefficient-slider-a')), findsOneWidget);
    expect(find.byKey(const Key('coefficient-slider-b')), findsOneWidget);
  });

  testWidgets('a fixed coefficient has no slider',
      (WidgetTester tester) async {
    await tester.pumpWidget(_view(slopeExplorerSpec));

    expect(find.byType(Slider), findsOneWidget);
    expect(find.byKey(const Key('coefficient-slider-a')), findsOneWidget);
    expect(find.byKey(const Key('coefficient-slider-b')), findsNothing);
  });

  testWidgets('moving a slider updates the formula and the plotted points in '
      'the same frame', (WidgetTester tester) async {
    await tester.pumpWidget(_view(twoSliderExplorerSpec));
    expect(_plottedPoints(tester).last, const PlotPoint(6, 6));

    final Slider slopeSlider = tester.widget<Slider>(
      find.descendant(
        of: find.byKey(const Key('coefficient-slider-a')),
        matching: find.byType(Slider),
      ),
    );
    slopeSlider.onChanged!(5);
    await tester.pump();

    expect(_formula(tester), 'f(x) = \u22120,5x');
    expect(_plottedPoints(tester).last, const PlotPoint(6, -3));
    expect(find.text('a = \u22120,5'), findsOneWidget);
  });

  testWidgets('each slider changes only its own coefficient',
      (WidgetTester tester) async {
    await tester.pumpWidget(_view(twoSliderExplorerSpec));

    final Slider interceptSlider = tester.widget<Slider>(
      find.descendant(
        of: find.byKey(const Key('coefficient-slider-b')),
        matching: find.byType(Slider),
      ),
    );
    interceptSlider.onChanged!(7);
    await tester.pump();

    expect(_formula(tester), 'f(x) = x + 3');
    expect(_plottedPoints(tester).first, const PlotPoint(-6, -3));
  });

  testWidgets('dragging the slider on screen moves the value',
      (WidgetTester tester) async {
    await tester.pumpWidget(_view(slopeExplorerSpec));

    await tester.ensureVisible(find.byType(Slider));
    await tester.pumpAndSettle();
    await tester.drag(find.byType(Slider), const Offset(-600, 0));
    await tester.pump();

    expect(_formula(tester), 'f(x) = \u22123x');
  });
}
