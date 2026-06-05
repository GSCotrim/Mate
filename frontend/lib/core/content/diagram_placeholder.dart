import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../theme/mate_colors.dart';

class DiagramPlaceholder extends StatelessWidget {
  const DiagramPlaceholder({required this.caption, this.height = 150, super.key});

  final String caption;
  final double height;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: CustomPaint(
        painter: _DiagramPainter(),
        child: SizedBox(
          height: height,
          width: double.infinity,
          child: Center(
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 18),
              child: Text(
                caption,
                textAlign: TextAlign.center,
                style: const TextStyle(
                  fontFamily: 'monospace',
                  fontSize: 12,
                  color: MateColors.brandGreen,
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _DiagramPainter extends CustomPainter {
  static const double _radius = 14;
  static const double _stripeGap = 18;

  @override
  void paint(Canvas canvas, Size size) {
    final RRect rect = RRect.fromRectAndRadius(
      Offset.zero & size,
      const Radius.circular(_radius),
    );

    canvas.save();
    canvas.clipRRect(rect);
    final Paint stripe = Paint()
      ..color = MateColors.brandGreen.withValues(alpha: 0.05)
      ..strokeWidth = 9
      ..style = PaintingStyle.stroke;
    final double span = size.width + size.height;
    for (double d = -size.height; d < span; d += _stripeGap) {
      canvas.drawLine(
        Offset(d, 0),
        Offset(d + size.height, size.height),
        stripe,
      );
    }
    canvas.restore();

    _drawDashedRRect(canvas, rect);
  }

  void _drawDashedRRect(Canvas canvas, RRect rect) {
    final Paint border = Paint()
      ..color = MateColors.brandGreen.withValues(alpha: 0.35)
      ..strokeWidth = 1.5
      ..style = PaintingStyle.stroke;
    final Path path = Path()..addRRect(rect);
    const double dash = 6;
    const double gap = 5;
    for (final metric in path.computeMetrics()) {
      double distance = 0;
      while (distance < metric.length) {
        final double next = math.min(distance + dash, metric.length);
        canvas.drawPath(metric.extractPath(distance, next), border);
        distance = next + gap;
      }
    }
  }

  @override
  bool shouldRepaint(_DiagramPainter oldDelegate) => false;
}
