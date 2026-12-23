import 'drawable_number.dart';

const double _smallestDrawableSpan = 1e-6;

class AxisRange {
  const AxisRange({required this.min, required this.max});

  final double min;
  final double max;

  double get span => max - min;

  static AxisRange? tryParse(Object? json) {
    if (json case {'min': final num min, 'max': final num max}
        when isDrawable(min) && isDrawable(max)) {
      final AxisRange range = AxisRange(
        min: min.toDouble(),
        max: max.toDouble(),
      );
      return range.span >= _smallestDrawableSpan ? range : null;
    }
    return null;
  }

  @override
  bool operator ==(Object other) {
    return other is AxisRange && other.min == min && other.max == max;
  }

  @override
  int get hashCode => Object.hash(min, max);
}
