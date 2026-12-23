import 'package:flutter/widgets.dart';

import 'plot_projection.dart';

class PlotSurface {
  const PlotSurface({
    required this.canvas,
    required this.size,
    required this.projection,
  });

  final Canvas canvas;
  final Size size;
  final PlotProjection projection;
}
