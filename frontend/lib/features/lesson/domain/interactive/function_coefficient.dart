import 'coefficient_range.dart';
import 'drawable_number.dart';

class FunctionCoefficient {
  const FunctionCoefficient({
    required this.name,
    required this.value,
    this.range,
  });

  final String name;
  final double value;
  final CoefficientRange? range;

  bool get isAdjustable => range != null;

  static FunctionCoefficient? tryParse(String name, Object? json) {
    if (json is! Map<Object?, Object?>) {
      return null;
    }
    final Object? value = json['value'];
    final Object? rawRange = json['range'];
    final CoefficientRange? range = CoefficientRange.tryParse(rawRange);
    final bool rangeIsMalformed = rawRange != null && range == null;
    if (value is! num || !isDrawable(value) || rangeIsMalformed) {
      return null;
    }
    return FunctionCoefficient(
      name: name,
      value: value.toDouble(),
      range: range,
    );
  }

  @override
  bool operator ==(Object other) {
    return other is FunctionCoefficient &&
        other.name == name &&
        other.value == value &&
        other.range == range;
  }

  @override
  int get hashCode => Object.hash(name, value, range);
}
