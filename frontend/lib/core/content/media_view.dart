import 'dart:io';
import 'dart:typed_data';

import 'package:flutter/material.dart';
import 'package:flutter_cache_manager/flutter_cache_manager.dart';
import 'package:flutter_svg/flutter_svg.dart';
import 'package:google_fonts/google_fonts.dart';

import '../theme/mate_colors.dart';
import 'diagram_placeholder.dart';

abstract class MediaBytesLoader {
  Future<Uint8List> load({required String url, required String cacheKey});
}

class CacheManagerMediaBytesLoader implements MediaBytesLoader {
  CacheManagerMediaBytesLoader({BaseCacheManager? cacheManager})
      : _cacheManager = cacheManager ?? DefaultCacheManager();

  final BaseCacheManager _cacheManager;

  @override
  Future<Uint8List> load({
    required String url,
    required String cacheKey,
  }) async {
    final File file = await _cacheManager.getSingleFile(url, key: cacheKey);
    return file.readAsBytes();
  }
}

class MediaViewModel {
  const MediaViewModel({
    required this.key,
    required this.url,
    required this.contentType,
    required this.altText,
    this.width,
    this.height,
  });

  final String key;
  final String url;
  final String contentType;
  final String altText;
  final int? width;
  final int? height;

  bool get isVector => contentType == 'image/svg+xml';
}

class MediaView extends StatefulWidget {
  const MediaView({required this.media, this.loader, super.key});

  final MediaViewModel media;
  final MediaBytesLoader? loader;

  @override
  State<MediaView> createState() => _MediaViewState();
}

class _MediaViewState extends State<MediaView> {
  late Future<Uint8List> _bytes;
  late MediaBytesLoader _loader;

  @override
  void initState() {
    super.initState();
    _loader = widget.loader ?? CacheManagerMediaBytesLoader();
    _bytes = _load();
  }

  @override
  void didUpdateWidget(MediaView oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.media.key != widget.media.key ||
        oldWidget.media.url != widget.media.url) {
      _loader = widget.loader ?? CacheManagerMediaBytesLoader();
      _bytes = _load();
    }
  }

  Future<Uint8List> _load() {
    return _loader.load(url: widget.media.url, cacheKey: widget.media.key);
  }

  @override
  Widget build(BuildContext context) {
    final double? reservedHeight = widget.media.height?.toDouble();

    return _FigureCard(
      caption: widget.media.altText,
      child: FutureBuilder<Uint8List>(
        future: _bytes,
        builder: (BuildContext context, AsyncSnapshot<Uint8List> snapshot) {
          if (snapshot.connectionState != ConnectionState.done) {
            return DiagramPlaceholder(
              caption: widget.media.altText,
              height: reservedHeight ?? 150,
            );
          }
          if (snapshot.hasError || snapshot.data == null) {
            return _MediaUnavailable(altText: widget.media.altText);
          }
          return _MediaImage(media: widget.media, bytes: snapshot.data!);
        },
      ),
    );
  }
}

class _MediaImage extends StatelessWidget {
  const _MediaImage({required this.media, required this.bytes});

  final MediaViewModel media;
  final Uint8List bytes;

  @override
  Widget build(BuildContext context) {
    final double? width = media.width?.toDouble();
    final double? height = media.height?.toDouble();

    if (media.isVector) {
      return SvgPicture.memory(
        bytes,
        width: width,
        height: height,
        fit: BoxFit.contain,
        semanticsLabel: media.altText,
        placeholderBuilder: (BuildContext context) => DiagramPlaceholder(
          caption: media.altText,
          height: height ?? 150,
        ),
      );
    }

    return Image.memory(
      bytes,
      width: width,
      height: height,
      fit: BoxFit.contain,
      semanticLabel: media.altText,
      errorBuilder: (BuildContext context, Object error, StackTrace? stack) =>
          _MediaUnavailable(altText: media.altText),
    );
  }
}

class _FigureCard extends StatelessWidget {
  const _FigureCard({required this.child, required this.caption});

  final Widget child;
  final String caption;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      margin: const EdgeInsets.symmetric(vertical: 6),
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: MateColors.white,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: MateColors.hairline),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.center,
        children: <Widget>[
          ClipRRect(
            borderRadius: BorderRadius.circular(10),
            child: child,
          ),
          if (caption.isNotEmpty) ...<Widget>[
            const SizedBox(height: 10),
            Text(
              caption,
              textAlign: TextAlign.center,
              style: GoogleFonts.plusJakartaSans(
                fontSize: 13,
                fontWeight: FontWeight.w400,
                height: 1.4,
                color: MateColors.inkSecondary,
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _MediaUnavailable extends StatelessWidget {
  const _MediaUnavailable({required this.altText});

  final String altText;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 28),
      decoration: BoxDecoration(
        color: MateColors.badgeLockBg,
        borderRadius: BorderRadius.circular(10),
      ),
      child: Column(
        children: <Widget>[
          const Icon(
            Icons.broken_image_outlined,
            color: MateColors.inkTertiary,
            size: 28,
          ),
          const SizedBox(height: 8),
          Text(
            'imagem indisponível',
            textAlign: TextAlign.center,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 13,
              fontWeight: FontWeight.w600,
              color: MateColors.inkTertiary,
            ),
          ),
          if (altText.isNotEmpty) ...<Widget>[
            const SizedBox(height: 4),
            Text(
              altText,
              textAlign: TextAlign.center,
              style: GoogleFonts.plusJakartaSans(
                fontSize: 12,
                fontWeight: FontWeight.w400,
                color: MateColors.inkTertiary,
              ),
            ),
          ],
        ],
      ),
    );
  }
}
