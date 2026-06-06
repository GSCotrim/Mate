import 'dart:typed_data';

import 'package:flutter/material.dart';
import 'package:flutter_svg/flutter_svg.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/content/media_view.dart';

class _RecordingLoader implements MediaBytesLoader {
  _RecordingLoader(this.bytes);

  final Uint8List bytes;
  String? requestedUrl;
  String? requestedCacheKey;

  @override
  Future<Uint8List> load({
    required String url,
    required String cacheKey,
  }) async {
    requestedUrl = url;
    requestedCacheKey = cacheKey;
    return bytes;
  }
}

class _FailingLoader implements MediaBytesLoader {
  @override
  Future<Uint8List> load({
    required String url,
    required String cacheKey,
  }) async {
    throw Exception('network down');
  }
}

const String _svgBody =
    '<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10">'
    '<rect width="10" height="10" fill="green"/></svg>';

final Uint8List _transparentPng = Uint8List.fromList(<int>[
  0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, //
  0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
  0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
  0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, 0xC4,
  0x89, 0x00, 0x00, 0x00, 0x0D, 0x49, 0x44, 0x41,
  0x54, 0x78, 0x9C, 0x62, 0x00, 0x01, 0x00, 0x00,
  0x05, 0x00, 0x01, 0x0D, 0x0A, 0x2D, 0xB4, 0x00,
  0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44, 0xAE,
  0x42, 0x60, 0x82,
]);

Widget _pump(Widget child) {
  return MaterialApp(home: Scaffold(body: SingleChildScrollView(child: child)));
}

void main() {
  testWidgets('renders an SVG ref via SvgPicture and caches by key',
      (WidgetTester tester) async {
    final _RecordingLoader loader =
        _RecordingLoader(Uint8List.fromList(_svgBody.codeUnits));

    await tester.pumpWidget(
      _pump(
        MediaView(
          loader: loader,
          media: const MediaViewModel(
            key: 'media/diagram.svg',
            url: 'https://bucket/media/diagram.svg?sig=abc',
            contentType: 'image/svg+xml',
            altText: 'Um diagrama',
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byType(SvgPicture), findsOneWidget);
    expect(find.byType(Image), findsNothing);
    expect(loader.requestedCacheKey, 'media/diagram.svg');
    expect(loader.requestedUrl, 'https://bucket/media/diagram.svg?sig=abc');
  });

  testWidgets('renders a raster ref via Image and caches by key',
      (WidgetTester tester) async {
    final _RecordingLoader loader = _RecordingLoader(_transparentPng);

    await tester.pumpWidget(
      _pump(
        MediaView(
          loader: loader,
          media: const MediaViewModel(
            key: 'media/photo.png',
            url: 'https://bucket/media/photo.png?sig=def',
            contentType: 'image/png',
            altText: 'Uma figura',
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byType(Image), findsOneWidget);
    expect(find.byType(SvgPicture), findsNothing);
    expect(loader.requestedCacheKey, 'media/photo.png');
  });

  testWidgets('shows the caption beneath the figure',
      (WidgetTester tester) async {
    final _RecordingLoader loader =
        _RecordingLoader(Uint8List.fromList(_svgBody.codeUnits));

    await tester.pumpWidget(
      _pump(
        MediaView(
          loader: loader,
          media: const MediaViewModel(
            key: 'media/diagram.svg',
            url: 'https://bucket/media/diagram.svg',
            contentType: 'image/svg+xml',
            altText: 'Legenda da figura',
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Legenda da figura'), findsOneWidget);
  });

  testWidgets('shows an unavailable fallback when the load fails',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(
        MediaView(
          loader: _FailingLoader(),
          media: const MediaViewModel(
            key: 'media/missing.png',
            url: 'https://bucket/media/missing.png',
            contentType: 'image/png',
            altText: 'Indisponível',
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('imagem indisponível'), findsOneWidget);
  });
}
