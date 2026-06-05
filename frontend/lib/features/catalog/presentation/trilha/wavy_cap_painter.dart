import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';

class WavyCapPainter extends CustomPainter {
  const WavyCapPainter({this.color = MateColors.brandGreen});

  final Color color;

  static const double _designWidth = 310;
  static const double _designHeight = 30;

  @override
  void paint(Canvas canvas, Size size) {
    final double sx = size.width / _designWidth;
    final double sy = size.height / _designHeight;

    Offset p(double x, double y) => Offset(x * sx, y * sy);

    final Path path = Path()..moveTo(p(0, 16).dx, p(0, 16).dy);
    path.quadraticBezierTo(p(38, 2).dx, p(38, 2).dy, p(77, 14).dx, p(77, 14).dy);
    path.quadraticBezierTo(
      p(116, 26).dx,
      p(116, 26).dy,
      p(155, 14).dx,
      p(155, 14).dy,
    );
    path.quadraticBezierTo(
      p(194, 2).dx,
      p(194, 2).dy,
      p(233, 14).dx,
      p(233, 14).dy,
    );
    path.quadraticBezierTo(
      p(272, 26).dx,
      p(272, 26).dy,
      p(310, 16).dx,
      p(310, 16).dy,
    );
    path.lineTo(p(310, 30).dx, p(310, 30).dy);
    path.lineTo(p(0, 30).dx, p(0, 30).dy);
    path.close();

    canvas.drawPath(path, Paint()..color = color);
  }

  @override
  bool shouldRepaint(covariant WavyCapPainter oldDelegate) =>
      oldDelegate.color != color;
}
