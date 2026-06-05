import 'dart:math' as math;

import 'package:flutter/widgets.dart';

class TrilhaGeometry {
  const TrilhaGeometry({
    required this.count,
    required this.width,
    this.amp = 86,
    this.gap = 150,
    this.topPad = 70,
    this.bottomPad = 120,
  });

  final int count;
  final double width;
  final double amp;
  final double gap;
  final double topPad;
  final double bottomPad;

  double get height => topPad + math.max(0, count - 1) * gap + bottomPad;

  Offset centerFor(int index) {
    final double cx = width / 2;
    return Offset(cx + amp * math.sin(index * 0.8), topPad + index * gap);
  }

  bool isLeftOfCenter(int index) => centerFor(index).dx < width / 2;
}
