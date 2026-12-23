import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/axis_range.dart';

void main() {
  group('AxisRange', () {
    test('span is max minus min', () {
      expect(const AxisRange(min: -6, max: 6).span, 12);
    });

    test('tryParse accepts integers and doubles and ignores extra keys', () {
      expect(
        AxisRange.tryParse(<String, dynamic>{'min': -6, 'max': 6.5, 'unit': 'm'}),
        const AxisRange(min: -6, max: 6.5),
      );
    });

    test('tryParse accepts a very wide and a very narrow range', () {
      expect(
        AxisRange.tryParse(<String, dynamic>{'min': -2000, 'max': 2000}),
        const AxisRange(min: -2000, max: 2000),
      );
      expect(
        AxisRange.tryParse(<String, dynamic>{'min': 0, 'max': 0.001}),
        const AxisRange(min: 0, max: 0.001),
      );
    });

    test('tryParse rejects everything the plot cannot work with', () {
      final List<Object?> rejected = <Object?>[
        null,
        'text',
        <dynamic>[],
        <String, dynamic>{'min': -6},
        <String, dynamic>{'min': -6, 'max': null},
        <String, dynamic>{'min': '-6', 'max': 6},
        <String, dynamic>{'min': 6, 'max': 6},
        <String, dynamic>{'min': 7, 'max': 6},
        <String, dynamic>{'min': double.nan, 'max': 6},
        <String, dynamic>{'min': -6, 'max': double.infinity},
        <String, dynamic>{'min': -1e308, 'max': 1e308},
        <String, dynamic>{'min': 1e300, 'max': 1e305},
        <String, dynamic>{'min': 0, 'max': 1e-320},
        <String, dynamic>{'min': 0, 'max': 5e-324},
      ];

      for (final Object? json in rejected) {
        expect(AxisRange.tryParse(json), isNull, reason: '$json');
      }
    });

    test('equality and hashCode use both bounds', () {
      expect(const AxisRange(min: 0, max: 1), const AxisRange(min: 0, max: 1));
      expect(
        const AxisRange(min: 0, max: 1).hashCode,
        const AxisRange(min: 0, max: 1).hashCode,
      );
      expect(
        const AxisRange(min: 0, max: 1),
        isNot(const AxisRange(min: 0, max: 2)),
      );
    });
  });
}
