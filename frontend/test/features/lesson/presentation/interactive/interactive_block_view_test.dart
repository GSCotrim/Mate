import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/interactive_spec.dart';
import 'package:mate/features/lesson/presentation/interactive/function_explorer_view.dart';
import 'package:mate/features/lesson/presentation/interactive/interactive_block_view.dart';

import '../../interactive_samples.dart';

Widget _view({String? prompt, InteractiveSpec spec = slopeExplorerSpec}) {
  return MaterialApp(
    home: Scaffold(
      body: SingleChildScrollView(
        child: InteractiveBlockView(prompt: prompt, spec: spec),
      ),
    ),
  );
}

InteractiveSpec _parsed(Map<String, dynamic> coefficients, Map<String, dynamic> viewport) {
  final Map<String, dynamic> json = slopeExplorerJson();
  final Map<String, dynamic> parameters =
      json['parameters'] as Map<String, dynamic>;
  parameters['coefficients'] = coefficients;
  parameters['viewport'] = viewport;
  return InteractiveSpec.read(json).spec!;
}

void main() {
  testWidgets('shows the prompt as plain text above the explorer',
      (WidgetTester tester) async {
    await tester.pumpWidget(_view(prompt: 'Arraste **o** controle.'));

    expect(find.text('Arraste **o** controle.'), findsOneWidget);
    expect(find.byType(FunctionExplorerView), findsOneWidget);
    expect(
      tester.getTopLeft(find.byKey(const Key('interactive-prompt'))).dy,
      lessThan(tester.getTopLeft(find.byType(FunctionExplorerView)).dy),
    );
  });

  testWidgets('shows no prompt when it is absent',
      (WidgetTester tester) async {
    await tester.pumpWidget(_view());

    expect(find.byKey(const Key('interactive-prompt')), findsNothing);
    expect(find.byType(FunctionExplorerView), findsOneWidget);
  });

  testWidgets('every spec that parses is drawn without an error, however '
      'extreme its numbers', (WidgetTester tester) async {
    final List<InteractiveSpec> extremes = <InteractiveSpec>[
      _parsed(
        <String, dynamic>{
          'a': <String, dynamic>{
            'value': 1e6,
            'range': <String, dynamic>{'min': 0, 'max': 1e6, 'step': 100},
          },
          'b': <String, dynamic>{'value': -1e6, 'range': null},
        },
        <String, dynamic>{
          'x': <String, dynamic>{'min': -1e6, 'max': 1e6},
          'y': <String, dynamic>{'min': 0, 'max': 1e-6},
        },
      ),
      _parsed(
        <String, dynamic>{
          'a': <String, dynamic>{
            'value': 0,
            'range': <String, dynamic>{'min': 0, 'max': 1e-9, 'step': 1e-13},
          },
          'b': <String, dynamic>{'value': 1e-320, 'range': null},
        },
        <String, dynamic>{
          'x': <String, dynamic>{'min': 999999.999999, 'max': 1e6},
          'y': <String, dynamic>{'min': -1e6, 'max': -999999},
        },
      ),
    ];

    for (final InteractiveSpec spec in extremes) {
      await tester.pumpWidget(_view(spec: spec));

      expect(tester.takeException(), isNull);
    }
  });
}
