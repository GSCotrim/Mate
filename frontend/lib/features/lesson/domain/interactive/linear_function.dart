const String linearSlopeName = 'a';
const String linearInterceptName = 'b';

const String _formulaPrefix = 'f(x) = ';
const String _variable = 'x';
const String _minusSign = '\u2212';
const String _plusJoiner = ' + ';
const String _minusJoiner = ' \u2212 ';
const int _hundredthsPerUnit = 100;

double evaluateLinear(Map<String, double> coefficients, double x) {
  return coefficients[linearSlopeName]! * x + coefficients[linearInterceptName]!;
}

String linearFormula(
  Map<String, double> coefficients,
  String Function(double) formatNumber,
) {
  final double slope = _roundToHundredths(coefficients[linearSlopeName]!);
  final double intercept =
      _roundToHundredths(coefficients[linearInterceptName]!);
  if (slope == 0) {
    return '$_formulaPrefix${formatNumber(intercept)}';
  }
  final String slopeTerm = _slopeTerm(slope, formatNumber);
  if (intercept == 0) {
    return '$_formulaPrefix$slopeTerm';
  }
  final String joiner = intercept < 0 ? _minusJoiner : _plusJoiner;
  return '$_formulaPrefix$slopeTerm$joiner${formatNumber(intercept.abs())}';
}

String _slopeTerm(double slope, String Function(double) formatNumber) {
  if (slope == 1) {
    return _variable;
  }
  if (slope == -1) {
    return '$_minusSign$_variable';
  }
  return '${formatNumber(slope)}$_variable';
}

double _roundToHundredths(double value) {
  return (value * _hundredthsPerUnit).round() / _hundredthsPerUnit;
}
