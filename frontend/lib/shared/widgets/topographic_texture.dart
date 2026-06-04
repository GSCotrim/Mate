import 'dart:math' as math;

import 'package:flutter/material.dart';

class TopographicTexture extends StatelessWidget {
  const TopographicTexture({required this.color, this.child, super.key});

  final Color color;
  final Widget? child;

  @override
  Widget build(BuildContext context) {
    return CustomPaint(
      painter: _DotPainter(color: color.withValues(alpha: 0.14)),
      child: child,
    );
  }
}

class _DotPainter extends CustomPainter {
  const _DotPainter({required this.color});

  final Color color;

  static const double _spacing = 12;
  static const double _radius = 1.5;

  @override
  void paint(Canvas canvas, Size size) {
    final Paint paint = Paint()..color = color;
    final Offset origin = Offset(size.width * 1.16, -size.height * 0.16);
    final double maxRadius = size.width * 1.4 + size.height;

    for (double r = _spacing; r < maxRadius; r += _spacing) {
      final double circumference = 2 * math.pi * r;
      final int count = (circumference / _spacing).floor().clamp(1, 4000);
      final double step = (2 * math.pi) / count;
      for (int i = 0; i < count; i++) {
        final double angle = step * i;
        final double dx = origin.dx + r * math.cos(angle);
        final double dy = origin.dy + r * math.sin(angle);
        if (dx < -_radius ||
            dy < -_radius ||
            dx > size.width + _radius ||
            dy > size.height + _radius) {
          continue;
        }
        canvas.drawCircle(Offset(dx, dy), _radius, paint);
      }
    }
  }

  @override
  bool shouldRepaint(covariant _DotPainter oldDelegate) =>
      oldDelegate.color != color;
}
