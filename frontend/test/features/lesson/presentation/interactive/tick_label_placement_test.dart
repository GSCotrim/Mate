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
const List<double> _plotHeights = <double>[10, 24, 40, 300, 367];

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

    test('keeps the lowest label that still clears the row of x labels just '
        'below its tick', () {
      expect(yTickLabelOffset(267, _box), const PlotPoint(3, 270));
    });

    test('leaves out the label of the tick on the bottom edge, where the row '
        'of x labels sits', () {
      expect(yTickLabelOffset(300, _box), isNull);
    });

    test('leaves out a label that would reach into the row of x labels', () {
      expect(yTickLabelOffset(268, _box), isNull);
    });

    test('every drawn label sits just below its tick inside the plot', () {
      for (final double tickY in _tickPixels) {
        final PlotPoint? offset = yTickLabelOffset(tickY, _box);
        if (offset == null) {
          continue;
        }

        expect(offset, PlotPoint(3, tickY + 3), reason: '$tickY');
        expect(offset.x + _box.labelWidth, lessThanOrEqualTo(300), reason: '$tickY');
      }
    });

    test('no drawn label shares a pixel row with the x labels, whatever the '
        'plot height', () {
      for (final double plotHeight in _plotHeights) {
        final TickLabelBox box = TickLabelBox(
          plotWidth: 300,
          plotHeight: plotHeight,
          labelWidth: 20,
          labelHeight: 12,
        );
        final double xLabelRowTop = xTickLabelOffset(0, box).y;
        for (double tickY = 0; tickY <= plotHeight; tickY++) {
          final PlotPoint? offset = yTickLabelOffset(tickY, box);
          if (offset == null) {
            continue;
          }

          expect(
            offset.y + box.labelHeight,
            lessThanOrEqualTo(xLabelRowTop),
            reason: '$tickY of $plotHeight',
          );
        }
      }
    });
  });

  test('a plot smaller than a label keeps the x label at the plot start and '
      'draws no y label', () {
    const TickLabelBox tiny = TickLabelBox(
      plotWidth: 10,
      plotHeight: 10,
      labelWidth: 20,
      labelHeight: 12,
    );

    expect(xTickLabelOffset(10, tiny), const PlotPoint(0, 0));
    expect(yTickLabelOffset(10, tiny), isNull);
  });
}
