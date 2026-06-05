import 'dart:math' as math;
import 'dart:ui' show PathMetric;

import 'package:flutter/material.dart';

import 'biome.dart';
import 'trilha_geometry.dart';

class TrilhaBackgroundPainter extends CustomPainter {
  const TrilhaBackgroundPainter({
    required this.geometry,
    required this.biomes,
  });

  final TrilhaGeometry geometry;
  final List<Biome> biomes;

  static const Color _trailUnder = Color(0x121A1A1A);
  static const Color _trailBase = Color(0xFFEFE9DC);

  @override
  void paint(Canvas canvas, Size size) {
    _paintBiomeBands(canvas, size);
    _paintTrail(canvas);
  }

  void _paintBiomeBands(Canvas canvas, Size size) {
    if (biomes.isEmpty) {
      return;
    }
    final double bandHeight = size.height / biomes.length;
    for (int i = 0; i < biomes.length; i++) {
      final Biome biome = biomes[i];
      final Rect rect = Rect.fromLTWH(0, i * bandHeight, size.width, bandHeight);
      final Paint band = Paint()
        ..shader = LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: <Color>[biome.top, biome.bottom],
        ).createShader(rect);
      canvas.drawRect(rect, band);
      _paintStripes(canvas, rect, biome.accent);
    }
  }

  void _paintStripes(Canvas canvas, Rect rect, Color accent) {
    canvas.save();
    canvas.clipRect(rect);
    final Paint stripe = Paint()
      ..color = accent.withValues(alpha: 0.06)
      ..strokeWidth = 10
      ..style = PaintingStyle.stroke;
    const double spacing = 20;
    final double diagonal = rect.width + rect.height;
    for (double offset = -rect.height; offset < diagonal; offset += spacing) {
      final double x = rect.left + offset;
      canvas.drawLine(
        Offset(x, rect.top),
        Offset(x - rect.height / math.tan(math.pi / 4), rect.bottom),
        stripe,
      );
    }
    canvas.restore();
  }

  void _paintTrail(Canvas canvas) {
    if (geometry.count == 0) {
      return;
    }
    final Path path = _buildPath();

    final Paint under = Paint()
      ..color = _trailUnder
      ..style = PaintingStyle.stroke
      ..strokeWidth = 16
      ..strokeCap = StrokeCap.round;
    final Paint base = Paint()
      ..color = _trailBase
      ..style = PaintingStyle.stroke
      ..strokeWidth = 12
      ..strokeCap = StrokeCap.round;

    canvas.drawPath(path, under);
    canvas.drawPath(path, base);
    _paintDashed(canvas, path);
  }

  void _paintDashed(Canvas canvas, Path path) {
    final Paint dash = Paint()
      ..color = const Color(0xE6FFFFFF)
      ..style = PaintingStyle.stroke
      ..strokeWidth = 3
      ..strokeCap = StrokeCap.round;
    const double on = 1;
    const double off = 15;
    for (final PathMetric metric in path.computeMetrics()) {
      double distance = 0;
      while (distance < metric.length) {
        final double next = math.min(distance + on, metric.length);
        canvas.drawPath(metric.extractPath(distance, next), dash);
        distance = next + off;
      }
    }
  }

  Path _buildPath() {
    final Path path = Path();
    Offset previous = geometry.centerFor(0);
    path.moveTo(previous.dx, previous.dy);
    for (int i = 1; i < geometry.count; i++) {
      final Offset current = geometry.centerFor(i);
      final double midY = (previous.dy + current.dy) / 2;
      path.cubicTo(
        previous.dx,
        midY,
        current.dx,
        midY,
        current.dx,
        current.dy,
      );
      previous = current;
    }
    return path;
  }

  @override
  bool shouldRepaint(covariant TrilhaBackgroundPainter oldDelegate) {
    return oldDelegate.geometry.count != geometry.count ||
        oldDelegate.geometry.width != geometry.width ||
        oldDelegate.biomes != biomes;
  }
}
