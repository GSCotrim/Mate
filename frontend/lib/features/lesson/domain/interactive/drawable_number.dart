const double _largestDrawableMagnitude = 1e6;

bool isDrawable(num number) {
  return number.isFinite && number.abs() <= _largestDrawableMagnitude;
}
