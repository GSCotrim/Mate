const int _decimalPlaces = 2;
const String _zero = '0';
const String _machineSeparator = '.';
const String _decimalSeparator = ',';
const String _minusSign = '\u2212';
final RegExp _trailingZeros = RegExp(r'\.?0+$');

String formatDecimal(double value) {
  final String magnitude = value
      .abs()
      .toStringAsFixed(_decimalPlaces)
      .replaceFirst(_trailingZeros, '');
  if (magnitude == _zero) {
    return _zero;
  }
  final String localized =
      magnitude.replaceFirst(_machineSeparator, _decimalSeparator);
  return value < 0 ? '$_minusSign$localized' : localized;
}
