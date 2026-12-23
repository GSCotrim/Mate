import 'package:flutter/material.dart';
import 'package:flutter/semantics.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/presentation/interactive/coefficient_slider.dart';

import '../../interactive_samples.dart';

Widget _slider({required double value, ValueChanged<double>? onChanged}) {
  return MaterialApp(
    home: Scaffold(
      body: CoefficientSlider(
        coefficient: adjustableSlope,
        value: value,
        onChanged: onChanged ?? (double _) {},
      ),
    ),
  );
}

void main() {
  testWidgets('shows the name and the formatted value above the slider',
      (WidgetTester tester) async {
    await tester.pumpWidget(_slider(value: -0.5));

    expect(find.text('a = \u22120,5'), findsOneWidget);
  });

  testWidgets('the slider runs over whole step indexes',
      (WidgetTester tester) async {
    await tester.pumpWidget(_slider(value: -0.5));

    final Slider slider = tester.widget<Slider>(find.byType(Slider));
    expect(slider.min, 0);
    expect(slider.max, 12);
    expect(slider.divisions, 12);
    expect(slider.value, 5);
  });

  testWidgets('onChanged reports the coefficient value of the chosen step',
      (WidgetTester tester) async {
    final List<double> reported = <double>[];
    await tester.pumpWidget(_slider(value: 1, onChanged: reported.add));

    tester.widget<Slider>(find.byType(Slider)).onChanged!(11);

    expect(reported, <double>[2.5]);
  });

  testWidgets('announces a semantic label and the formatted value',
      (WidgetTester tester) async {
    final SemanticsHandle handle = tester.ensureSemantics();
    await tester.pumpWidget(_slider(value: -0.5));

    final SemanticsData semantics =
        tester.getSemantics(find.byType(Slider)).getSemanticsData();
    expect(semantics.label, 'Coeficiente a');
    expect(semantics.value, '\u22120,5');
    final Slider slider = tester.widget<Slider>(find.byType(Slider));
    expect(slider.semanticFormatterCallback!(12), '3');
    handle.dispose();
  });
}
