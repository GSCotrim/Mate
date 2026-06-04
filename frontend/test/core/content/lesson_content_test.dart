import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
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
}
