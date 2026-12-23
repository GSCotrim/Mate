import '../../domain/interactive/plot_point.dart';
import '../../domain/interactive/plot_viewport.dart';

class PlotProjection {
  const PlotProjection({
    required this.viewport,
    required this.width,
    required this.height,
  });

  final PlotViewport viewport;
  final double width;
  final double height;

  PlotPoint toPixel(PlotPoint dataPoint) {
    return PlotPoint(
      (dataPoint.x - viewport.x.min) / viewport.x.span * width,
      (viewport.y.max - dataPoint.y) / viewport.y.span * height,
    );
  }
}
