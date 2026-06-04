import 'package:flutter/material.dart';

import 'mate_colors.dart';

@immutable
class MateSemanticColors extends ThemeExtension<MateSemanticColors> {
  const MateSemanticColors({
    required this.success,
    required this.successSurface,
    required this.successOnSurface,
    required this.warning,
    required this.warningOnSurface,
    required this.danger,
    required this.dangerSurface,
    required this.dangerOnSurface,
    required this.hairline,
  });

  final Color success;
  final Color successSurface;
  final Color successOnSurface;
  final Color warning;
  final Color warningOnSurface;
  final Color danger;
  final Color dangerSurface;
  final Color dangerOnSurface;
  final Color hairline;

  static const MateSemanticColors light = MateSemanticColors(
    success: MateColors.success,
    successSurface: MateColors.successSurface,
    successOnSurface: MateColors.successOnSurface,
    warning: MateColors.gold,
    warningOnSurface: MateColors.goldOnSurface,
    danger: MateColors.terracotta,
    dangerSurface: MateColors.terracottaSurface,
    dangerOnSurface: MateColors.terracottaOnSurface,
    hairline: MateColors.hairline,
  );

  @override
  MateSemanticColors copyWith({
    Color? success,
    Color? successSurface,
    Color? successOnSurface,
    Color? warning,
    Color? warningOnSurface,
    Color? danger,
    Color? dangerSurface,
    Color? dangerOnSurface,
    Color? hairline,
  }) {
    return MateSemanticColors(
      success: success ?? this.success,
      successSurface: successSurface ?? this.successSurface,
      successOnSurface: successOnSurface ?? this.successOnSurface,
      warning: warning ?? this.warning,
      warningOnSurface: warningOnSurface ?? this.warningOnSurface,
      danger: danger ?? this.danger,
      dangerSurface: dangerSurface ?? this.dangerSurface,
      dangerOnSurface: dangerOnSurface ?? this.dangerOnSurface,
      hairline: hairline ?? this.hairline,
    );
  }

  @override
  MateSemanticColors lerp(
    covariant ThemeExtension<MateSemanticColors>? other,
    double t,
  ) {
    if (other is! MateSemanticColors) {
      return this;
    }
    return MateSemanticColors(
      success: Color.lerp(success, other.success, t)!,
      successSurface: Color.lerp(successSurface, other.successSurface, t)!,
      successOnSurface: Color.lerp(successOnSurface, other.successOnSurface, t)!,
      warning: Color.lerp(warning, other.warning, t)!,
      warningOnSurface: Color.lerp(warningOnSurface, other.warningOnSurface, t)!,
      danger: Color.lerp(danger, other.danger, t)!,
      dangerSurface: Color.lerp(dangerSurface, other.dangerSurface, t)!,
      dangerOnSurface: Color.lerp(dangerOnSurface, other.dangerOnSurface, t)!,
      hairline: Color.lerp(hairline, other.hairline, t)!,
    );
  }
}
