import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/plot_point.dart';
import 'package:mate/features/lesson/presentation/interactive/tick_label_box.dart';
import 'package:mate/features/lesson/presentation/interactive/tick_label_placement.dart';

const TickLabelBox _box = TickLabelBox(
  plotWidth: 300,
  plotHeight: 300,
  labelWidth: 20,
  labelHeight: 12,
);
const List<double> _tickPixels = <double>[0, 50, 100, 150, 200, 250, 300];

void main() {
  group('xTickLabelOffset', () {
    test('puts the label just right of the tick on the bottom row', () {
      expect(xTickLabelOffset(150, _box), const PlotPoint(153, 285));
    });

    test('keeps the label of the tick on the right edge fully visible', () {
      expect(xTickLabelOffset(300, _box), const PlotPoint(277, 285));
    });

    test('every label lies inside the plot', () {
      for (final double tickX in _tickPixels) {
        final PlotPoint offset = xTickLabelOffset(tickX, _box);

        expect(offset.x, greaterThanOrEqualTo(0), reason: '$tickX');
        expect(offset.x + _box.labelWidth, lessThanOrEqualTo(300), reason: '$tickX');
        expect(offset.y + _box.labelHeight, lessThanOrEqualTo(300), reason: '$tickX');
      }
    });
  });

  group('yTickLabelOffset', () {
    test('puts the label just below the tick on the left column', () {
      expect(yTickLabelOffset(150, _box), const PlotPoint(3, 153));
    });

    test('keeps the label of the tick on the bottom edge fully visible and '
        'above the row of x labels', () {
      final PlotPoint bottomTick = yTickLabelOffset(300, _box);
      final PlotPoint firstXLabel = xTickLabelOffset(0, _box);

      expect(bottomTick, const PlotPoint(3, 270));
      expect(bottomTick.y + _box.labelHeight, lessThanOrEqualTo(firstXLabel.y));
    });

    test('every label lies inside the plot', () {
      for (final double tickY in _tickPixels) {
        final PlotPoint offset = yTickLabelOffset(tickY, _box);

        expect(offset.y, greaterThanOrEqualTo(0), reason: '$tickY');
        expect(offset.y + _box.labelHeight, lessThanOrEqualTo(300), reason: '$tickY');
        expect(offset.x + _box.labelWidth, lessThanOrEqualTo(300), reason: '$tickY');
      }
    });
  });

  test('a plot smaller than a label keeps the offsets at the plot start', () {
    const TickLabelBox tiny = TickLabelBox(
      plotWidth: 10,
      plotHeight: 10,
      labelWidth: 20,
      labelHeight: 12,
    );

    expect(xTickLabelOffset(10, tiny), const PlotPoint(0, 0));
    expect(yTickLabelOffset(10, tiny), const PlotPoint(3, 0));
  });
}
