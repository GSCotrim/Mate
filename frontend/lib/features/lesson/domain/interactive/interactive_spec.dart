import 'function_coefficient.dart';
import 'function_family.dart';
import 'interactive_spec_reading.dart';
import 'plot_viewport.dart';

sealed class InteractiveSpec {
  const InteractiveSpec();

  static InteractiveSpecReading read(Object? json) {
    return switch (json) {
      {
        'kind': FunctionExplorerSpec.kind,
        'parameters': final Object? parameters,
      } =>
        FunctionExplorerSpec.read(parameters),
      _ => const InteractiveSpecReading.unrecognised(),
    };
  }
}

class FunctionExplorerSpec extends InteractiveSpec {
  const FunctionExplorerSpec({
    required this.family,
    required this.coefficients,
    required this.viewport,
  });

  final FunctionFamily family;
  final List<FunctionCoefficient> coefficients;
  final PlotViewport viewport;

  static const String kind = 'FUNCTION_EXPLORER';

  static InteractiveSpecReading read(Object? json) {
    if (!recognises(json)) {
      return const InteractiveSpecReading.unrecognised();
    }
    final FunctionExplorerSpec? spec = tryParse(json);
    return spec == null
        ? const InteractiveSpecReading.malformed()
        : InteractiveSpecReading.parsed(spec);
  }

  static bool recognises(Object? json) {
    if (json case {'family': final String wireFamily}) {
      return FunctionFamily.fromWireName(wireFamily) != null;
    }
    return false;
  }

  static FunctionExplorerSpec? tryParse(Object? json) {
    if (json case {
      'family': final String wireFamily,
      'coefficients': final Map<Object?, Object?> rawCoefficients,
      'viewport': final Object? rawViewport,
    }) {
      final FunctionFamily? family = FunctionFamily.fromWireName(wireFamily);
      final PlotViewport? viewport = PlotViewport.tryParse(rawViewport);
      if (family == null || viewport == null) {
        return null;
      }
      final List<FunctionCoefficient>? coefficients =
          _parseCoefficients(family, rawCoefficients);
      if (coefficients == null) {
        return null;
      }
      return FunctionExplorerSpec(
        family: family,
        coefficients: coefficients,
        viewport: viewport,
      );
    }
    return null;
  }

  static List<FunctionCoefficient>? _parseCoefficients(
    FunctionFamily family,
    Map<Object?, Object?> rawCoefficients,
  ) {
    if (rawCoefficients.length != family.coefficientNames.length) {
      return null;
    }
    final List<FunctionCoefficient> coefficients = <FunctionCoefficient>[];
    for (final String name in family.coefficientNames) {
      final FunctionCoefficient? coefficient =
          FunctionCoefficient.tryParse(name, rawCoefficients[name]);
      if (coefficient == null) {
        return null;
      }
      coefficients.add(coefficient);
    }
    return List<FunctionCoefficient>.unmodifiable(coefficients);
  }

  @override
  bool operator ==(Object other) {
    return other is FunctionExplorerSpec &&
        other.family == family &&
        other.viewport == viewport &&
        _sameCoefficients(other.coefficients);
  }

  bool _sameCoefficients(List<FunctionCoefficient> others) {
    if (others.length != coefficients.length) {
      return false;
    }
    for (int index = 0; index < coefficients.length; index++) {
      if (others[index] != coefficients[index]) {
        return false;
      }
    }
    return true;
  }

  @override
  int get hashCode =>
      Object.hash(family, viewport, Object.hashAll(coefficients));
}
