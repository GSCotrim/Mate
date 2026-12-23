import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/axis_range.dart';
import 'package:mate/features/lesson/domain/interactive/plot_point.dart';
import 'package:mate/features/lesson/domain/interactive/plot_viewport.dart';

void main() {
  group('PlotViewport', () {
    test('tryParse reads both axes', () {
      expect(
        PlotViewport.tryParse(<String, dynamic>{
          'x': <String, dynamic>{'min': -6, 'max': 6},
          'y': <String, dynamic>{'min': 0, 'max': 10},
        }),
        const PlotViewport(
          x: AxisRange(min: -6, max: 6),
          y: AxisRange(min: 0, max: 10),
        ),
      );
    });

    test('tryParse rejects a missing or malformed axis', () {
      final List<Object?> rejected = <Object?>[
        null,
        <String, dynamic>{},
        <String, dynamic>{
          'x': <String, dynamic>{'min': -6, 'max': 6},
        },
        <String, dynamic>{
          'x': <String, dynamic>{'min': -6, 'max': 6},
          'y': <String, dynamic>{'min': 6, 'max': 6},
        },
      ];

      for (final Object? json in rejected) {
        expect(PlotViewport.tryParse(json), isNull, reason: '$json');
      }
    });
  });

  group('PlotPoint', () {
    test('equality and hashCode use both coordinates', () {
      expect(const PlotPoint(1, 2), const PlotPoint(1, 2));
      expect(const PlotPoint(1, 2).hashCode, const PlotPoint(1, 2).hashCode);
      expect(const PlotPoint(1, 2), isNot(const PlotPoint(2, 1)));
    });
  });
}
