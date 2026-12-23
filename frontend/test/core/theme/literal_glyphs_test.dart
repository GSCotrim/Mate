import 'dart:typed_data';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/content/lesson_content.dart';
import 'package:mate/core/content/media_view.dart';
import 'package:mate/core/theme/app_theme.dart';

const FontFeature _contextualAlternatesDisabled = FontFeature.disable('calt');

const String _plainText = 'Calcule 3x quando x = 2';
const String _emphasisedEquation = '2x + 1 = 7';
const String _lessonProse = 'Resolva *$_emphasisedEquation*';
const String _figureCaption = 'Reta y = 3x - 1';
const String _typedAnswer = '3x - 1';
const int _captionAndAlternativeText = 2;

class _FailingLoader implements MediaBytesLoader {
  @override
  Future<Uint8List> load({
    required String url,
    required String cacheKey,
  }) async {
    throw Exception('network down');
  }
}

Widget _themed(Widget child) {
  return MaterialApp(
    theme: buildMateTheme(),
    home: Scaffold(body: SingleChildScrollView(child: child)),
  );
}

List<TextStyle> _stylesIn(
  InlineSpan span,
  String content,
  TextStyle inherited,
) {
  if (span is! TextSpan) {
    return const <TextStyle>[];
  }
  final TextStyle own = inherited.merge(span.style);
  return <TextStyle>[
    if (span.text?.contains(content) ?? false) own,
    for (final InlineSpan child in span.children ?? const <InlineSpan>[])
      ..._stylesIn(child, content, own),
  ];
}

List<TextStyle> _paintedStylesOf(WidgetTester tester, String content) {
  return <TextStyle>[
    for (final RichText paragraph
        in tester.widgetList<RichText>(find.byType(RichText)))
      ..._stylesIn(paragraph.text, content, const TextStyle()),
  ];
}

Matcher _keepsTypedGlyphsLiteral() {
  return isA<TextStyle>().having(
    (TextStyle style) => style.fontFeatures,
    'fontFeatures',
    contains(_contextualAlternatesDisabled),
  );
}

void main() {
  // testWidgets, though the tester is unused: google_fonts reports a failed
  // font load asynchronously, which fails this file at random under test().
  testWidgets('every theme text style keeps typed glyphs literal',
      (WidgetTester tester) async {
    final TextTheme textTheme = buildMateTheme().textTheme;
    final Map<String, TextStyle?> styles = <String, TextStyle?>{
      'displayLarge': textTheme.displayLarge,
      'displayMedium': textTheme.displayMedium,
      'displaySmall': textTheme.displaySmall,
      'headlineLarge': textTheme.headlineLarge,
      'headlineMedium': textTheme.headlineMedium,
      'headlineSmall': textTheme.headlineSmall,
      'titleLarge': textTheme.titleLarge,
      'titleMedium': textTheme.titleMedium,
      'titleSmall': textTheme.titleSmall,
      'bodyLarge': textTheme.bodyLarge,
      'bodyMedium': textTheme.bodyMedium,
      'bodySmall': textTheme.bodySmall,
      'labelLarge': textTheme.labelLarge,
      'labelMedium': textTheme.labelMedium,
      'labelSmall': textTheme.labelSmall,
    };

    for (final MapEntry<String, TextStyle?> style in styles.entries) {
      expect(style.value, _keepsTypedGlyphsLiteral(), reason: style.key);
    }
  });

  testWidgets('text without an explicit style keeps typed glyphs literal',
      (WidgetTester tester) async {
    await tester.pumpWidget(_themed(const Text(_plainText)));

    final List<TextStyle> painted = _paintedStylesOf(tester, _plainText);

    expect(painted, isNotEmpty);
    expect(painted, everyElement(_keepsTypedGlyphsLiteral()));
  });

  testWidgets('emphasised lesson prose keeps typed glyphs literal',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _themed(const LessonContent(markdown: _lessonProse)),
    );
    await tester.pumpAndSettle();

    final List<TextStyle> painted =
        _paintedStylesOf(tester, _emphasisedEquation);

    expect(painted, isNotEmpty);
    expect(painted, everyElement(_keepsTypedGlyphsLiteral()));
    expect(
      painted,
      everyElement(
        isA<TextStyle>().having(
          (TextStyle style) => style.fontStyle,
          'fontStyle',
          FontStyle.italic,
        ),
      ),
    );
  });

  testWidgets('the caption and the alternative text of an unavailable figure '
      'keep typed glyphs literal', (WidgetTester tester) async {
    await tester.pumpWidget(
      _themed(
        MediaView(
          media: const MediaViewModel(
            key: 'media/reta.svg',
            url: 'https://bucket/media/reta.svg',
            contentType: 'image/svg+xml',
            altText: _figureCaption,
          ),
          loader: _FailingLoader(),
        ),
      ),
    );
    await tester.pumpAndSettle();

    final List<TextStyle> painted = _paintedStylesOf(tester, _figureCaption);

    expect(painted, hasLength(_captionAndAlternativeText));
    expect(painted, everyElement(_keepsTypedGlyphsLiteral()));
  });

  testWidgets('text typed by the student keeps typed glyphs literal',
      (WidgetTester tester) async {
    await tester.pumpWidget(_themed(const TextField()));
    await tester.enterText(find.byType(TextField), _typedAnswer);
    await tester.pump();

    final EditableText typed =
        tester.widget<EditableText>(find.byType(EditableText));

    expect(typed.controller.text, _typedAnswer);
    expect(typed.style, _keepsTypedGlyphsLiteral());
  });
}
