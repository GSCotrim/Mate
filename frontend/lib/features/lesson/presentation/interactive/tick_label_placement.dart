import 'dart:math' as math;

import '../../domain/interactive/plot_point.dart';
import 'tick_label_box.dart';

const double _edgeInset = 3;
const double _plotStart = 0;

PlotPoint xTickLabelOffset(double tickX, TickLabelBox box) {
  final double farthestLeft = box.plotWidth - box.labelWidth - _edgeInset;
  return PlotPoint(
    _withinPlot(tickX + _edgeInset, farthestLeft),
    _xLabelRowTop(box),
  );
}

PlotPoint yTickLabelOffset(double tickY, TickLabelBox box) {
  final double lowestTop = _xLabelRowTop(box) - _edgeInset - box.labelHeight;
  return PlotPoint(_edgeInset, _withinPlot(tickY + _edgeInset, lowestTop));
}

double _xLabelRowTop(TickLabelBox box) {
  return math.max(_plotStart, box.plotHeight - box.labelHeight - _edgeInset);
}

double _withinPlot(double preferred, double largest) {
  return math.max(_plotStart, math.min(preferred, largest));
}
