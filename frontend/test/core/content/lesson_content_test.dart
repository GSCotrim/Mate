import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/content/diagram_placeholder.dart';
import 'package:mate/core/content/formula_card.dart';
import 'package:mate/core/content/lesson_content.dart';

Widget _pump(String markdown) {
  return MaterialApp(
    home: Scaffold(
      body: SingleChildScrollView(child: LessonContent(markdown: markdown)),
    ),
  );
}

void main() {
  testWidgets('renders markdown with inline and block LaTeX without throwing',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(
        r'# Title' "\n\n"
        r'Energy is $E=mc^2$ and water is $H_2O$.' "\n\n"
        r'$$\frac{a}{b}$$',
      ),
    );
    await tester.pumpAndSettle();

    expect(tester.takeException(), isNull);
    expect(find.byType(LessonContent), findsOneWidget);
  });

  testWidgets('renders plain markdown without throwing',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump('Just **bold** text.'));
    await tester.pumpAndSettle();

    expect(tester.takeException(), isNull);
  });

  testWidgets('renders a formula fence as a FormulaCard, not literal backticks',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump('''
Antes.

```formula
Na → Na⁺ + e⁻
```

Depois.
'''));
    await tester.pumpAndSettle();

    expect(find.byType(FormulaCard), findsOneWidget);
    expect(find.textContaining('```', findRichText: true), findsNothing);
    expect(find.textContaining('Antes.', findRichText: true), findsOneWidget);
    expect(find.textContaining('Depois.', findRichText: true), findsOneWidget);
  });

  testWidgets('renders a diagram fence as a DiagramPlaceholder with its caption',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump('''
```diagram
transferência de elétron (Na → Cl)
```
'''));
    await tester.pumpAndSettle();

    expect(find.byType(DiagramPlaceholder), findsOneWidget);
    expect(
      find.textContaining('transferência de elétron', findRichText: true),
      findsOneWidget,
    );
    expect(find.textContaining('```', findRichText: true), findsNothing);
  });
}
