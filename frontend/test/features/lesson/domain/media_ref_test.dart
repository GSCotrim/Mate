import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/media_ref.dart';

void main() {
  group('MediaRef.fromJson', () {
    test('parses all fields including width and height', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'key': 'media/abc.svg',
        'url': 'https://bucket.example/media/abc.svg?signature=xyz',
        'contentType': 'image/svg+xml',
        'altText': 'Êxodo rural',
        'width': 480,
        'height': 320,
      };

      final MediaRef ref = MediaRef.fromJson(json);

      expect(ref.key, 'media/abc.svg');
      expect(ref.url, 'https://bucket.example/media/abc.svg?signature=xyz');
      expect(ref.contentType, 'image/svg+xml');
      expect(ref.altText, 'Êxodo rural');
      expect(ref.width, 480);
      expect(ref.height, 320);
      expect(ref.isVector, isTrue);
    });

    test('allows null width and height', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'key': 'media/photo.jpg',
        'url': 'https://bucket.example/media/photo.jpg',
        'contentType': 'image/jpeg',
        'altText': 'Figura da prova',
        'width': null,
        'height': null,
      };

      final MediaRef ref = MediaRef.fromJson(json);

      expect(ref.width, isNull);
      expect(ref.height, isNull);
      expect(ref.isVector, isFalse);
    });

    test('treats a missing width/height as null', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'key': 'media/photo.png',
        'url': 'https://bucket.example/media/photo.png',
        'contentType': 'image/png',
        'altText': 'Sem dimensões',
      };

      final MediaRef ref = MediaRef.fromJson(json);

      expect(ref.width, isNull);
      expect(ref.height, isNull);
    });

    test('value equality holds for identical payloads', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'key': 'media/abc.svg',
        'url': 'https://bucket.example/media/abc.svg',
        'contentType': 'image/svg+xml',
        'altText': 'X',
        'width': 10,
        'height': 20,
      };

      expect(MediaRef.fromJson(json), MediaRef.fromJson(json));
    });
  });
}
