import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';

import '../../../../core/theme/mate_colors.dart';
import '../../domain/interactive/plot_point.dart';
import '../../domain/interactive/plot_viewport.dart';
import 'decimal_format.dart';
import 'plot_projection.dart';
import 'plot_surface.dart';
import 'tick_label_box.dart';
import 'tick_label_placement.dart';

class FunctionPlotPainter extends CustomPainter {
  const FunctionPlotPainter({
    required this.points,
    required this.xTicks,
    required this.yTicks,
    required this.viewport,
  });

  final List<PlotPoint> points;
  final List<double> xTicks;
  final List<double> yTicks;
  final PlotViewport viewport;

  static const double _gridStrokeWidth = 1;
  static const double _axisStrokeWidth = 1.5;
  static const double _curveStrokeWidth = 3;
  static const double _tickLabelFontSize = 10;
  static const double _origin = 0;
  static const double _plotStart = 0;

  @override
  void paint(Canvas canvas, Size size) {
    final PlotSurface surface = PlotSurface(
      canvas: canvas,
      size: size,
      projection: PlotProjection(
        viewport: viewport,
        width: size.width,
        height: size.height,
      ),
    );
    canvas.save();
    canvas.clipRect(Offset.zero & size);
    _paintGrid(surface);
    _paintAxes(surface);
    _paintTickLabels(surface);
    _paintCurve(surface);
    canvas.restore();
  }

  void _paintGrid(PlotSurface surface) {
    final Paint paint = _stroke(MateColors.hairline, _gridStrokeWidth);
    for (final double tick in xTicks) {
      _paintVerticalLine(surface, tick, paint);
    }
    for (final double tick in yTicks) {
      _paintHorizontalLine(surface, tick, paint);
    }
  }

  void _paintAxes(PlotSurface surface) {
    final Paint paint = _stroke(MateColors.inkSecondary, _axisStrokeWidth);
    if (viewport.y.min <= _origin && _origin <= viewport.y.max) {
      _paintHorizontalLine(surface, _origin, paint);
    }
    if (viewport.x.min <= _origin && _origin <= viewport.x.max) {
      _paintVerticalLine(surface, _origin, paint);
    }
  }

  void _paintTickLabels(PlotSurface surface) {
    for (final double tick in xTicks) {
      final TextPainter label = _label(tick);
      final PlotPoint offset = xTickLabelOffset(
        _pixelX(surface, tick),
        _boxFor(surface, label),
      );
      _paintLabel(surface, label, offset);
    }
    for (final double tick in yTicks) {
      final TextPainter label = _label(tick);
      final PlotPoint? offset = yTickLabelOffset(
        _pixelY(surface, tick),
        _boxFor(surface, label),
      );
      _paintLabel(surface, label, offset);
    }
  }

  TickLabelBox _boxFor(PlotSurface surface, TextPainter label) {
    return TickLabelBox(
      plotWidth: surface.size.width,
      plotHeight: surface.size.height,
      labelWidth: label.width,
      labelHeight: label.height,
    );
  }

  void _paintLabel(PlotSurface surface, TextPainter label, PlotPoint? offset) {
    if (offset != null) {
      label.paint(surface.canvas, Offset(offset.x, offset.y));
    }
    label.dispose();
  }

  void _paintCurve(PlotSurface surface) {
    if (points.isEmpty) {
      return;
    }
    final Path path = Path();
    final PlotPoint start = surface.projection.toPixel(points.first);
    path.moveTo(start.x, start.y);
    for (final PlotPoint point in points.skip(1)) {
      final PlotPoint pixel = surface.projection.toPixel(point);
      path.lineTo(pixel.x, pixel.y);
    }
    surface.canvas.drawPath(
      path,
      _stroke(MateColors.brandGreen, _curveStrokeWidth)
        ..strokeJoin = StrokeJoin.round
        ..strokeCap = StrokeCap.round,
    );
  }

  void _paintVerticalLine(PlotSurface surface, double dataX, Paint paint) {
    final double x = _pixelX(surface, dataX);
    surface.canvas.drawLine(
      Offset(x, _plotStart),
      Offset(x, surface.size.height),
      paint,
    );
  }

  void _paintHorizontalLine(PlotSurface surface, double dataY, Paint paint) {
    final double y = _pixelY(surface, dataY);
    surface.canvas.drawLine(
      Offset(_plotStart, y),
      Offset(surface.size.width, y),
      paint,
    );
  }

  double _pixelX(PlotSurface surface, double dataX) {
    return surface.projection.toPixel(PlotPoint(dataX, viewport.y.min)).x;
  }

  double _pixelY(PlotSurface surface, double dataY) {
    return surface.projection.toPixel(PlotPoint(viewport.x.min, dataY)).y;
  }

  Paint _stroke(Color color, double width) {
    return Paint()
      ..color = color
      ..strokeWidth = width
      ..style = PaintingStyle.stroke;
  }

  TextPainter _label(double tick) {
    return TextPainter(
      text: TextSpan(
        text: formatDecimal(tick),
        style: const TextStyle(
          color: MateColors.inkTertiary,
          fontSize: _tickLabelFontSize,
        ),
      ),
      textDirection: TextDirection.ltr,
    )..layout();
  }

  @override
  bool shouldRepaint(FunctionPlotPainter oldDelegate) {
    return !listEquals(oldDelegate.points, points) ||
        !listEquals(oldDelegate.xTicks, xTicks) ||
        !listEquals(oldDelegate.yTicks, yTicks) ||
        oldDelegate.viewport != viewport;
  }
}
