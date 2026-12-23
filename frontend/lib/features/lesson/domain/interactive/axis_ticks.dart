import 'dart:math' as math;

import 'axis_range.dart';

const double _maximumIntervalCount = 6;
const List<int> _stepMantissas = <int>[1, 2, 5];
const int _decimalBase = 10;
const double _indexTolerance = 1e-9;

List<double> axisTicks(AxisRange range) {
  final (int mantissa, int exponent) = _tickStep(range.span);
  final double step = _scaled(mantissa, exponent);
  final int firstIndex = (range.min / step - _indexTolerance).ceil();
  final int lastIndex = (range.max / step + _indexTolerance).floor();
  return <double>[
    for (int index = firstIndex; index <= lastIndex; index++)
      _scaled(index * mantissa, exponent),
  ];
}

(int, int) _tickStep(double span) {
  final double smallestStep = span / _maximumIntervalCount;
  int exponent = (math.log(smallestStep) / math.ln10).floor() - 1;
  while (true) {
    for (final int mantissa in _stepMantissas) {
      if (span / _scaled(mantissa, exponent) <= _maximumIntervalCount) {
        return (mantissa, exponent);
      }
    }
    exponent++;
  }
}

double _scaled(int multiple, int exponent) {
  if (exponent >= 0) {
    return multiple * math.pow(_decimalBase, exponent).toDouble();
  }
  return multiple / math.pow(_decimalBase, -exponent);
}
