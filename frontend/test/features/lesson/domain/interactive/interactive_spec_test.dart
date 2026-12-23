import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/interactive_spec.dart';

import '../../interactive_samples.dart';

Map<String, dynamic> _parametersOf(Map<String, dynamic> json) =>
    json['parameters'] as Map<String, dynamic>;

void main() {
  group('InteractiveSpec.tryParse', () {
    test('parses a function explorer with coefficients in family order', () {
      expect(InteractiveSpec.tryParse(slopeExplorerJson()), slopeExplorerSpec);
    });

    test('ignores unknown extra keys at every level', () {
      final Map<String, dynamic> json = slopeExplorerJson()..['hint'] = 'later';
      _parametersOf(json)['grid'] = true;

      expect(InteractiveSpec.tryParse(json), slopeExplorerSpec);
    });

    test('returns null for an unknown, missing or non-string kind', () {
      expect(
        InteractiveSpec.tryParse(slopeExplorerJson()..['kind'] = 'UNIT_CIRCLE'),
        isNull,
      );
      expect(InteractiveSpec.tryParse(slopeExplorerJson()..remove('kind')), isNull);
      expect(InteractiveSpec.tryParse(slopeExplorerJson()..['kind'] = 7), isNull);
    });

    test('returns null when the envelope or parameters are not maps', () {
      expect(InteractiveSpec.tryParse(null), isNull);
      expect(InteractiveSpec.tryParse('text'), isNull);
      expect(
        InteractiveSpec.tryParse(slopeExplorerJson()..['parameters'] = 'text'),
        isNull,
      );
      expect(
        InteractiveSpec.tryParse(slopeExplorerJson()..remove('parameters')),
        isNull,
      );
    });

    test('returns null for an unknown family', () {
      final Map<String, dynamic> json = slopeExplorerJson();
      _parametersOf(json)['family'] = 'QUADRATIC';

      expect(InteractiveSpec.tryParse(json), isNull);
    });

    test('returns null unless the coefficients are exactly the family names', () {
      final Map<String, dynamic> missing = slopeExplorerJson();
      (_parametersOf(missing)['coefficients'] as Map<String, dynamic>).remove('b');
      final Map<String, dynamic> extra = slopeExplorerJson();
      (_parametersOf(extra)['coefficients'] as Map<String, dynamic>)['c'] =
          <String, dynamic>{'value': 1.0};
      final Map<String, dynamic> renamed = slopeExplorerJson();
      final Map<String, dynamic> renamedCoefficients =
          _parametersOf(renamed)['coefficients'] as Map<String, dynamic>;
      renamedCoefficients['c'] = renamedCoefficients.remove('b');

      expect(InteractiveSpec.tryParse(missing), isNull);
      expect(InteractiveSpec.tryParse(extra), isNull);
      expect(InteractiveSpec.tryParse(renamed), isNull);
    });

    test('returns null for a malformed coefficient or viewport', () {
      final Map<String, dynamic> badCoefficient = slopeExplorerJson();
      (_parametersOf(badCoefficient)['coefficients'] as Map<String, dynamic>)['a'] =
          <String, dynamic>{'value': 'one'};
      final Map<String, dynamic> badViewport = slopeExplorerJson();
      _parametersOf(badViewport)['viewport'] = <String, dynamic>{
        'x': <String, dynamic>{'min': 6.0, 'max': -6.0},
        'y': <String, dynamic>{'min': -6.0, 'max': 6.0},
      };

      expect(InteractiveSpec.tryParse(badCoefficient), isNull);
      expect(InteractiveSpec.tryParse(badViewport), isNull);
    });

    test('parses numbers and step counts well beyond the usual ones', () {
      final Map<String, dynamic> wide = slopeExplorerJson();
      _parametersOf(wide)['coefficients'] = <String, dynamic>{
        'a': <String, dynamic>{
          'value': 2000,
          'range': <String, dynamic>{'min': 1750, 'max': 2000, 'step': 1},
        },
        'b': <String, dynamic>{'value': -2000, 'range': null},
      };
      _parametersOf(wide)['viewport'] = <String, dynamic>{
        'x': <String, dynamic>{'min': -2000, 'max': 2000},
        'y': <String, dynamic>{'min': 0, 'max': 0.001},
      };

      final InteractiveSpec? spec = InteractiveSpec.tryParse(wide);

      expect(spec, isA<FunctionExplorerSpec>());
      expect(
        (spec! as FunctionExplorerSpec).coefficients.first.range!.stepCount,
        250,
      );
    });
  });

  group('InteractiveSpec.recognises', () {
    test('is true for a known kind and family even when the rest is malformed',
        () {
      final Map<String, dynamic> malformed = slopeExplorerJson();
      _parametersOf(malformed).remove('viewport');

      expect(InteractiveSpec.recognises(slopeExplorerJson()), isTrue);
      expect(InteractiveSpec.recognises(malformed), isTrue);
    });

    test('is false in every other case', () {
      final Map<String, dynamic> unknownFamily = slopeExplorerJson();
      _parametersOf(unknownFamily)['family'] = 'QUADRATIC';
      final Map<String, dynamic> nonStringFamily = slopeExplorerJson();
      _parametersOf(nonStringFamily)['family'] = 3;
      final List<Object?> unrecognised = <Object?>[
        null,
        'text',
        slopeExplorerJson()..['kind'] = 'UNIT_CIRCLE',
        slopeExplorerJson()..['kind'] = 3,
        slopeExplorerJson()..remove('kind'),
        slopeExplorerJson()..['parameters'] = 'text',
        slopeExplorerJson()..remove('parameters'),
        unknownFamily,
        nonStringFamily,
      ];

      for (final Object? json in unrecognised) {
        expect(InteractiveSpec.recognises(json), isFalse, reason: '$json');
      }
    });
  });

  group('FunctionExplorerSpec.recognises', () {
    test('is true for a known family even when the rest is malformed', () {
      expect(
        FunctionExplorerSpec.recognises(<String, dynamic>{'family': 'LINEAR'}),
        isTrue,
      );
    });

    test('is false for an unknown or non-string family and for non-maps', () {
      final List<Object?> unrecognised = <Object?>[
        null,
        'text',
        <String, dynamic>{},
        <String, dynamic>{'family': 'QUADRATIC'},
        <String, dynamic>{'family': 3},
      ];

      for (final Object? parameters in unrecognised) {
        expect(
          FunctionExplorerSpec.recognises(parameters),
          isFalse,
          reason: '$parameters',
        );
      }
    });
  });

  test('an unknown kind is unrecognised whatever its parameters hold', () {
    final List<Object?> anyParameters = <Object?>[
      null,
      'text',
      <String, dynamic>{'family': 'LINEAR'},
    ];

    for (final Object? parameters in anyParameters) {
      final Map<String, dynamic> json = <String, dynamic>{
        'kind': 'UNIT_CIRCLE',
        'parameters': parameters,
      };

      expect(InteractiveSpec.recognises(json), isFalse, reason: '$json');
      expect(InteractiveSpec.tryParse(json), isNull, reason: '$json');
    }
  });

  test('FunctionExplorerSpec equality covers family, coefficients and viewport',
      () {
    expect(InteractiveSpec.tryParse(slopeExplorerJson()).hashCode,
        slopeExplorerSpec.hashCode);
    expect(slopeExplorerSpec, isNot(twoSliderExplorerSpec));
  });
}
