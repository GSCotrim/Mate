import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/presentation/interactive/decimal_format.dart';

void main() {
  group('formatDecimal', () {
    test('drops trailing zeros and the trailing separator', () {
      expect(formatDecimal(2.0), '2');
      expect(formatDecimal(1000.0), '1000');
      expect(formatDecimal(10.0), '10');
    });

    test('uses a decimal comma', () {
      expect(formatDecimal(2.5), '2,5');
      expect(formatDecimal(0.25), '0,25');
    });

    test('uses the true minus sign for negatives', () {
      expect(formatDecimal(-0.5), '\u22120,5');
      expect(formatDecimal(-3), '\u22123');
    });

    test('never prints minus zero', () {
      expect(formatDecimal(-0.001), '0');
      expect(formatDecimal(-0.0), '0');
      expect(formatDecimal(0), '0');
    });

    test('rounds to two decimals', () {
      expect(formatDecimal(0.30000000000000004), '0,3');
      expect(formatDecimal(1.239), '1,24');
    });
  });
}
