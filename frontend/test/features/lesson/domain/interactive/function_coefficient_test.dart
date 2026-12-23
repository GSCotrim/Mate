import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/coefficient_range.dart';
import 'package:mate/features/lesson/domain/interactive/function_coefficient.dart';

void main() {
  group('FunctionCoefficient.tryParse', () {
    test('an absent or null range gives a fixed coefficient', () {
      const FunctionCoefficient fixed = FunctionCoefficient(name: 'b', value: 2);

      expect(
        FunctionCoefficient.tryParse('b', <String, dynamic>{'value': 2}),
        fixed,
      );
      expect(
        FunctionCoefficient.tryParse(
          'b',
          <String, dynamic>{'value': 2, 'range': null},
        ),
        fixed,
      );
      expect(fixed.isAdjustable, isFalse);
    });

    test('a range gives an adjustable coefficient', () {
      final FunctionCoefficient? coefficient = FunctionCoefficient.tryParse(
        'a',
        <String, dynamic>{
          'value': 1,
          'range': <String, dynamic>{'min': -3, 'max': 3, 'step': 0.5},
        },
      );

      expect(
        coefficient,
        const FunctionCoefficient(
          name: 'a',
          value: 1,
          range: CoefficientRange(min: -3, max: 3, step: 0.5),
        ),
      );
      expect(coefficient!.isAdjustable, isTrue);
    });

    test('accepts a large value', () {
      expect(
        FunctionCoefficient.tryParse('a', <String, dynamic>{'value': 2000}),
        const FunctionCoefficient(name: 'a', value: 2000),
      );
    });

    test('rejects a missing or non-numeric value and a malformed range', () {
      final List<Object?> rejected = <Object?>[
        null,
        3,
        <String, dynamic>{},
        <String, dynamic>{'value': '1'},
        <String, dynamic>{'value': double.infinity},
        <String, dynamic>{'value': 1e308},
        <String, dynamic>{'value': 1, 'range': 'wide'},
        <String, dynamic>{
          'value': 1,
          'range': <String, dynamic>{'min': 3, 'max': -3, 'step': 0.5},
        },
      ];

      for (final Object? json in rejected) {
        expect(FunctionCoefficient.tryParse('a', json), isNull, reason: '$json');
      }
    });
  });
}
