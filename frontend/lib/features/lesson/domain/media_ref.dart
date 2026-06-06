import 'package:flutter/foundation.dart';

@immutable
class MediaRef {
  const MediaRef({
    required this.key,
    required this.url,
    required this.contentType,
    required this.altText,
    this.width,
    this.height,
  });

  factory MediaRef.fromJson(Map<String, dynamic> json) {
    return MediaRef(
      key: json['key'] as String,
      url: json['url'] as String,
      contentType: json['contentType'] as String,
      altText: json['altText'] as String,
      width: (json['width'] as num?)?.toInt(),
      height: (json['height'] as num?)?.toInt(),
    );
  }

  final String key;
  final String url;
  final String contentType;
  final String altText;
  final int? width;
  final int? height;

  bool get isVector => contentType == 'image/svg+xml';

  @override
  bool operator ==(Object other) {
    return other is MediaRef &&
        other.key == key &&
        other.url == url &&
        other.contentType == contentType &&
        other.altText == altText &&
        other.width == width &&
        other.height == height;
  }

  @override
  int get hashCode => Object.hash(
        key,
        url,
        contentType,
        altText,
        width,
        height,
      );
}
