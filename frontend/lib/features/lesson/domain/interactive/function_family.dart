import 'linear_function.dart';

enum FunctionFamily {
  linear(
    'LINEAR',
    <String>[linearSlopeName, linearInterceptName],
    evaluateLinear,
    linearFormula,
  );

  const FunctionFamily(
    this.wireName,
    this.coefficientNames,
    this.evaluate,
    this.formula,
  );

  final String wireName;
  final List<String> coefficientNames;
  final double Function(Map<String, double> coefficients, double x) evaluate;
  final String Function(
    Map<String, double> coefficients,
    String Function(double) formatNumber,
  ) formula;

  static FunctionFamily? fromWireName(String wireName) {
    for (final FunctionFamily family in values) {
      if (family.wireName == wireName) {
        return family;
      }
    }
    return null;
  }
}
