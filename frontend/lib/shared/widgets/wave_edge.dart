import 'package:flutter/material.dart';

import '../../core/theme/mate_colors.dart';

class WaveEdge extends StatelessWidget {
  const WaveEdge({this.color = MateColors.white, this.height = 15, super.key});

  final Color color;
  final double height;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      height: height,
      width: double.infinity,
      child: CustomPaint(painter: _WavePainter(color: color)),
    );
  }
}

class _WavePainter extends CustomPainter {
  const _WavePainter({required this.color});

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final Paint paint = Paint()..color = color;
    final double w = size.width;
    final double h = size.height;
    final Path path = Path()..moveTo(0, h * 0.34);

    const int segments = 4;
    final double segmentWidth = w / segments;
    for (int i = 0; i < segments; i++) {
      final double startX = segmentWidth * i;
      final double controlX = startX + segmentWidth / 2;
      final double endX = startX + segmentWidth;
      final double controlY = i.isEven ? h * 0.92 : -h * 0.08;
      path.quadraticBezierTo(controlX, controlY, endX, h * 0.34);
    }
    path
      ..lineTo(w, h)
      ..lineTo(0, h)
      ..close();
    canvas.drawPath(path, paint);
  }

  @override
  bool shouldRepaint(covariant _WavePainter oldDelegate) =>
      oldDelegate.color != color;
}
