import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/content/diagram_placeholder.dart';
import 'package:mate/core/content/formula_card.dart';
import 'package:mate/core/content/lesson_content.dart';
import 'package:mate/core/content/media_view.dart';
import 'package:mate/features/lesson/domain/media_ref.dart';

Widget _pump(
  String markdown, {
  Map<String, MediaRef> media = const <String, MediaRef>{},
}) {
  return MaterialApp(
    home: Scaffold(
      body: SingleChildScrollView(
        child: LessonContent(markdown: markdown, media: media),
      ),
    ),
  );
}

const Map<String, MediaRef> _sampleMedia = <String, MediaRef>{
  'media/abc.svg': MediaRef(
    key: 'media/abc.svg',
    url: 'https://bucket/media/abc.svg',
    contentType: 'image/svg+xml',
    altText: 'Êxodo rural',
  ),
};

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

  testWidgets('resolves a mate-media markdown image to a MediaView',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(
        'Antes.\n\n![Êxodo rural](mate-media:media/abc.svg)\n\nDepois.',
        media: _sampleMedia,
      ),
    );
    await tester.pump();

    expect(find.byType(MediaView), findsOneWidget);
    expect(find.textContaining('Antes.', findRichText: true), findsOneWidget);
    expect(find.textContaining('Depois.', findRichText: true), findsOneWidget);
    expect(
      find.textContaining('mate-media', findRichText: true),
      findsNothing,
    );
  });

  testWidgets('migrates a legacy diagram fence with a media key to a MediaView',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump('''
```diagram
mate-media:media/abc.svg
```
''', media: _sampleMedia),
    );
    await tester.pump();

    expect(find.byType(MediaView), findsOneWidget);
  });

  testWidgets('falls back to a DiagramPlaceholder when the media key is unknown',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(
        '![Faltando](mate-media:media/missing.svg)',
      ),
    );
    await tester.pump();

    expect(find.byType(MediaView), findsNothing);
    expect(find.byType(DiagramPlaceholder), findsOneWidget);
    expect(
      find.textContaining('Faltando', findRichText: true),
      findsOneWidget,
    );
  });
}
