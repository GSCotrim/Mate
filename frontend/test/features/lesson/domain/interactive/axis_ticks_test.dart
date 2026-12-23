import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/axis_range.dart';
import 'package:mate/features/lesson/domain/interactive/axis_ticks.dart';

void main() {
  group('axisTicks', () {
    test('minus six to six uses a step of two', () {
      expect(
        axisTicks(const AxisRange(min: -6, max: 6)),
        <double>[-6, -4, -2, 0, 2, 4, 6],
      );
    });

    test('the step is the smallest of 1, 2 or 5 times a power of ten', () {
      expect(axisTicks(const AxisRange(min: 0, max: 6)), <double>[0, 1, 2, 3, 4, 5, 6]);
      expect(axisTicks(const AxisRange(min: 0, max: 30)), <double>[0, 5, 10, 15, 20, 25, 30]);
      expect(
        axisTicks(const AxisRange(min: -1000, max: 1000)),
        <double>[-1000, -500, 0, 500, 1000],
      );
    });

    test('ticks are the multiples of the step inside the range', () {
      expect(axisTicks(const AxisRange(min: -5, max: 7)), <double>[-4, -2, 0, 2, 4, 6]);
      expect(axisTicks(const AxisRange(min: 1, max: 11)), <double>[2, 4, 6, 8, 10]);
    });

    test('decimal steps are exact because ticks are computed by index', () {
      expect(
        axisTicks(const AxisRange(min: 0, max: 1)),
        <double>[0, 0.2, 0.4, 0.6, 0.8, 1],
      );
      expect(
        axisTicks(const AxisRange(min: -0.3, max: 0.3)),
        <double>[-0.3, -0.2, -0.1, 0, 0.1, 0.2, 0.3],
      );
    });
  });
}
