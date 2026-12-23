import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/interactive/interactive_spec.dart';
import 'package:mate/features/lesson/domain/interactive/interactive_spec_reading.dart';

import '../../interactive_samples.dart';

Map<String, dynamic> _parametersOf(Map<String, dynamic> json) =>
    json['parameters'] as Map<String, dynamic>;

void main() {
  group('InteractiveSpec.read spec', () {
    test('parses a function explorer with coefficients in family order', () {
      expect(InteractiveSpec.read(slopeExplorerJson()).spec, slopeExplorerSpec);
    });

    test('ignores unknown extra keys at every level', () {
      final Map<String, dynamic> json = slopeExplorerJson()..['hint'] = 'later';
      _parametersOf(json)['grid'] = true;

      expect(InteractiveSpec.read(json).spec, slopeExplorerSpec);
    });

    test('returns null for an unknown, missing or non-string kind', () {
      expect(
        InteractiveSpec.read(slopeExplorerJson()..['kind'] = 'UNIT_CIRCLE').spec,
        isNull,
      );
      expect(InteractiveSpec.read(slopeExplorerJson()..remove('kind')).spec, isNull);
      expect(InteractiveSpec.read(slopeExplorerJson()..['kind'] = 7).spec, isNull);
    });

    test('returns null when the envelope or parameters are not maps', () {
      expect(InteractiveSpec.read(null).spec, isNull);
      expect(InteractiveSpec.read('text').spec, isNull);
      expect(
        InteractiveSpec.read(slopeExplorerJson()..['parameters'] = 'text').spec,
        isNull,
      );
      expect(
        InteractiveSpec.read(slopeExplorerJson()..remove('parameters')).spec,
        isNull,
      );
    });

    test('returns null for an unknown family', () {
      final Map<String, dynamic> json = slopeExplorerJson();
      _parametersOf(json)['family'] = 'QUADRATIC';

      expect(InteractiveSpec.read(json).spec, isNull);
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

      expect(InteractiveSpec.read(missing).spec, isNull);
      expect(InteractiveSpec.read(extra).spec, isNull);
      expect(InteractiveSpec.read(renamed).spec, isNull);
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

      expect(InteractiveSpec.read(badCoefficient).spec, isNull);
      expect(InteractiveSpec.read(badViewport).spec, isNull);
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

      final InteractiveSpec? spec = InteractiveSpec.read(wide).spec;

      expect(spec, isA<FunctionExplorerSpec>());
      expect(
        (spec! as FunctionExplorerSpec).coefficients.first.range!.stepCount,
        250,
      );
    });
  });

  group('InteractiveSpec.read', () {
    test('gives the parsed spec of a well-formed known kind', () {
      final InteractiveSpecReading reading =
          InteractiveSpec.read(slopeExplorerJson());

      expect(reading.spec, slopeExplorerSpec);
      expect(reading.isRecognised, isTrue);
    });

    test('recognises a known kind and family that does not parse', () {
      final Map<String, dynamic> malformed = slopeExplorerJson();
      _parametersOf(malformed).remove('viewport');

      final InteractiveSpecReading reading = InteractiveSpec.read(malformed);

      expect(reading.spec, isNull);
      expect(reading.isRecognised, isTrue);
    });

    test('does not recognise an unknown kind whatever its parameters hold',
        () {
      final List<Object?> anyParameters = <Object?>[
        null,
        'text',
        <String, dynamic>{'family': 'LINEAR'},
        _parametersOf(slopeExplorerJson()),
      ];

      for (final Object? parameters in anyParameters) {
        final InteractiveSpecReading reading = InteractiveSpec.read(
          <String, dynamic>{'kind': 'UNIT_CIRCLE', 'parameters': parameters},
        );

        expect(reading.spec, isNull, reason: '$parameters');
        expect(reading.isRecognised, isFalse, reason: '$parameters');
      }
    });
  });

  group('InteractiveSpec.read isRecognised', () {
    test('is true for a known kind and family even when the rest is malformed',
        () {
      final Map<String, dynamic> malformed = slopeExplorerJson();
      _parametersOf(malformed).remove('viewport');

      expect(InteractiveSpec.read(slopeExplorerJson()).isRecognised, isTrue);
      expect(InteractiveSpec.read(malformed).isRecognised, isTrue);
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
        expect(InteractiveSpec.read(json).isRecognised, isFalse, reason: '$json');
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

      expect(InteractiveSpec.read(json).isRecognised, isFalse, reason: '$json');
      expect(InteractiveSpec.read(json).spec, isNull, reason: '$json');
    }
  });

  test('FunctionExplorerSpec equality covers family, coefficients and viewport',
      () {
    expect(InteractiveSpec.read(slopeExplorerJson()).spec.hashCode,
        slopeExplorerSpec.hashCode);
    expect(slopeExplorerSpec, isNot(twoSliderExplorerSpec));
  });
}
