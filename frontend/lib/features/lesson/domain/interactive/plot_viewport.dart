import 'axis_range.dart';

class PlotViewport {
  const PlotViewport({required this.x, required this.y});

  final AxisRange x;
  final AxisRange y;

  static PlotViewport? tryParse(Object? json) {
    if (json case {'x': final Object? rawX, 'y': final Object? rawY}) {
      final AxisRange? x = AxisRange.tryParse(rawX);
      final AxisRange? y = AxisRange.tryParse(rawY);
      if (x != null && y != null) {
        return PlotViewport(x: x, y: y);
      }
    }
    return null;
  }

  @override
  bool operator ==(Object other) {
    return other is PlotViewport && other.x == x && other.y == y;
  }

  @override
  int get hashCode => Object.hash(x, y);
}
