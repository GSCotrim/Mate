import 'drawable_number.dart';

const int _hundredthsPerUnit = 100;
const int _firstStepIndex = 0;
const int _smallestSliderStepCount = 1;
const int _largestSliderStepCount = 10000;

class CoefficientRange {
  const CoefficientRange({
    required this.min,
    required this.max,
    required this.step,
  });

  final double min;
  final double max;
  final double step;

  int get stepCount => ((max - min) / step).round();

  double valueAt(int stepIndex) {
    final int minimumHundredths = (min * _hundredthsPerUnit).round();
    final int stepHundredths = (step * _hundredthsPerUnit).round();
    return (minimumHundredths + stepIndex * stepHundredths) /
        _hundredthsPerUnit;
  }

  int stepIndexOf(double value) {
    return ((value - min) / step).round().clamp(_firstStepIndex, stepCount);
  }

  static CoefficientRange? tryParse(Object? json) {
    if (json case {
          'min': final num min,
          'max': final num max,
          'step': final num step,
        }
        when isDrawable(min) && isDrawable(max) && step.isFinite) {
      final CoefficientRange range = CoefficientRange(
        min: min.toDouble(),
        max: max.toDouble(),
        step: step.toDouble(),
      );
      if (range._isUsable) {
        return range;
      }
    }
    return null;
  }

  bool get _isUsable {
    if (min >= max || step <= 0) {
      return false;
    }
    final double stepQuotient = (max - min) / step;
    return stepQuotient.isFinite &&
        stepQuotient.round() >= _smallestSliderStepCount &&
        stepQuotient.round() <= _largestSliderStepCount;
  }

  @override
  bool operator ==(Object other) {
    return other is CoefficientRange &&
        other.min == min &&
        other.max == max &&
        other.step == step;
  }

  @override
  int get hashCode => Object.hash(min, max, step);
}
