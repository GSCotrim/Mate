import 'package:flutter/widgets.dart';

import '../../domain/interactive/axis_ticks.dart';
import '../../domain/interactive/function_family.dart';
import '../../domain/interactive/function_sampler.dart';
import '../../domain/interactive/plot_viewport.dart';
import 'function_plot_painter.dart';

class FunctionPlot extends StatelessWidget {
  const FunctionPlot({
    required this.family,
    required this.coefficientValues,
    required this.viewport,
    required this.semanticLabel,
    super.key,
  });

  final FunctionFamily family;
  final Map<String, double> coefficientValues;
  final PlotViewport viewport;
  final String semanticLabel;

  static const double _squareAspectRatio = 1;
  static const FunctionSampler _sampler = FunctionSampler();

  @override
  Widget build(BuildContext context) {
    return Semantics(
      label: semanticLabel,
      image: true,
      child: AspectRatio(
        aspectRatio: _squareAspectRatio,
        child: RepaintBoundary(
          child: CustomPaint(
            painter: FunctionPlotPainter(
              points: _sampler.sample(family, coefficientValues, viewport.x),
              xTicks: axisTicks(viewport.x),
              yTicks: axisTicks(viewport.y),
              viewport: viewport,
            ),
          ),
        ),
      ),
    );
  }
}
