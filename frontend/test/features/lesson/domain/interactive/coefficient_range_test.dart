import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/coefficient_range.dart';

void main() {
  group('CoefficientRange step arithmetic', () {
    const CoefficientRange halves = CoefficientRange(min: -3, max: 3, step: 0.5);

    test('stepCount is the number of steps between min and max', () {
      expect(halves.stepCount, 12);
      expect(const CoefficientRange(min: 0, max: 0.3, step: 0.1).stepCount, 3);
    });

    test('valueAt walks the grid from min to max', () {
      expect(halves.valueAt(0), -3);
      expect(halves.valueAt(5), -0.5);
      expect(halves.valueAt(12), 3);
    });

    test('a 0.1 step gives exact hundredths across the whole range', () {
      const CoefficientRange tenths = CoefficientRange(min: -1, max: 1, step: 0.1);
      const List<double> expected = <double>[
        -1, -0.9, -0.8, -0.7, -0.6, -0.5, -0.4, -0.3, -0.2, -0.1, 0,
        0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1,
      ];

      expect(tenths.stepCount, 20);
      expect(
        <double>[for (int index = 0; index <= 20; index++) tenths.valueAt(index)],
        expected,
      );
    });

    test('stepIndexOf is the inverse of valueAt and clamps into the range', () {
      expect(halves.stepIndexOf(-3), 0);
      expect(halves.stepIndexOf(-0.5), 5);
      expect(halves.stepIndexOf(3), 12);
      expect(halves.stepIndexOf(-50), 0);
      expect(halves.stepIndexOf(50), 12);
    });
  });

  group('CoefficientRange.tryParse', () {
    test('accepts a well-formed range', () {
      expect(
        CoefficientRange.tryParse(
          <String, dynamic>{'min': -3, 'max': 3.0, 'step': 0.5, 'unit': 'm'},
        ),
        const CoefficientRange(min: -3, max: 3, step: 0.5),
      );
    });

    test('accepts a wide range with many steps', () {
      expect(
        CoefficientRange.tryParse(
          <String, dynamic>{'min': -2000, 'max': -1750, 'step': 1},
        ),
        const CoefficientRange(min: -2000, max: -1750, step: 1),
      );
      expect(
        CoefficientRange.tryParse(
          <String, dynamic>{'min': 0, 'max': 10000, 'step': 1},
        )?.stepCount,
        10000,
      );
    });

    test('rejects everything the slider cannot work with', () {
      final List<Object?> rejected = <Object?>[
        null,
        'text',
        <String, dynamic>{'min': -3, 'max': 3},
        <String, dynamic>{'min': -3, 'max': 3, 'step': '0.5'},
        <String, dynamic>{'min': 3, 'max': 3, 'step': 0.5},
        <String, dynamic>{'min': 4, 'max': 3, 'step': 0.5},
        <String, dynamic>{'min': -3, 'max': 3, 'step': 0},
        <String, dynamic>{'min': -3, 'max': 3, 'step': -1},
        <String, dynamic>{'min': 0, 'max': 1, 'step': 100},
        <String, dynamic>{'min': double.nan, 'max': 3, 'step': 0.5},
        <String, dynamic>{'min': 0, 'max': 1, 'step': 5e-324},
        <String, dynamic>{'min': -1e308, 'max': 1e308, 'step': 1},
        <String, dynamic>{'min': 0, 'max': 1e306, 'step': 1e304},
        <String, dynamic>{'min': 0, 'max': 1, 'step': double.infinity},
        <String, dynamic>{'min': 0, 'max': 10001, 'step': 1},
      ];

      for (final Object? json in rejected) {
        expect(CoefficientRange.tryParse(json), isNull, reason: '$json');
      }
    });
  });
}
