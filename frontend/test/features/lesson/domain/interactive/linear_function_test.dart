import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/function_family.dart';
import 'package:mate/features/lesson/domain/interactive/linear_function.dart';

String _plain(double value) =>
    value == value.roundToDouble() ? value.toInt().toString() : value.toString();

String _formula(double a, double b) =>
    linearFormula(<String, double>{'a': a, 'b': b}, _plain);

void main() {
  test('evaluateLinear computes a times x plus b', () {
    expect(evaluateLinear(<String, double>{'a': 2, 'b': 1}, 3), 7);
    expect(evaluateLinear(<String, double>{'a': -0.5, 'b': -2}, 4), -4);
  });

  group('linearFormula', () {
    test('both terms', () {
      expect(_formula(2, 1), 'f(x) = 2x + 1');
    });

    test('a negative intercept is joined with a true minus sign', () {
      expect(_formula(2, -2), 'f(x) = 2x \u2212 2');
    });

    test('a slope of one or minus one has no number', () {
      expect(_formula(1, 0), 'f(x) = x');
      expect(_formula(-1, 3), 'f(x) = \u2212x + 3');
    });

    test('a zero intercept is omitted', () {
      expect(_formula(2.5, 0), 'f(x) = 2.5x');
    });

    test('a zero slope leaves only the intercept', () {
      expect(_formula(0, 3), 'f(x) = 3');
      expect(_formula(0, 0), 'f(x) = 0');
    });

    test('numbers are printed with the formatNumber argument', () {
      expect(
        linearFormula(
          <String, double>{'a': -0.5, 'b': -2},
          (double value) => '<$value>',
        ),
        'f(x) = <-0.5>x \u2212 <2.0>',
      );
      expect(
        linearFormula(
          <String, double>{'a': 0, 'b': -3},
          (double value) => '<$value>',
        ),
        'f(x) = <-3.0>',
      );
    });

    test('coefficients are compared after rounding to hundredths', () {
      expect(_formula(1.0000000001, 0.0000000001), 'f(x) = x');
    });
  });

  group('FunctionFamily', () {
    test('linear carries its wire name, coefficient names and functions', () {
      expect(FunctionFamily.linear.wireName, 'LINEAR');
      expect(FunctionFamily.linear.coefficientNames, <String>['a', 'b']);
      expect(
        FunctionFamily.linear.evaluate(<String, double>{'a': 2, 'b': 1}, 3),
        7,
      );
      expect(
        FunctionFamily.linear.formula(<String, double>{'a': 2, 'b': 1}, _plain),
        'f(x) = 2x + 1',
      );
    });

    test('fromWireName finds a known family and returns null otherwise', () {
      expect(FunctionFamily.fromWireName('LINEAR'), FunctionFamily.linear);
      expect(FunctionFamily.fromWireName('QUADRATIC'), isNull);
      expect(FunctionFamily.fromWireName('linear'), isNull);
    });
  });
}
