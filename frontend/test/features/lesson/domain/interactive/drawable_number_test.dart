import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/drawable_number.dart';

void main() {
  test('a finite number of moderate magnitude is drawable', () {
    expect(isDrawable(0), isTrue);
    expect(isDrawable(-2000), isTrue);
    expect(isDrawable(1e6), isTrue);
    expect(isDrawable(1e-320), isTrue);
  });

  test('a number too large to draw or not finite is not drawable', () {
    expect(isDrawable(1000000.5), isFalse);
    expect(isDrawable(-1e308), isFalse);
    expect(isDrawable(double.nan), isFalse);
    expect(isDrawable(double.infinity), isFalse);
    expect(isDrawable(double.negativeInfinity), isFalse);
  });
}
