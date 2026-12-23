import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

import 'mate_colors.dart';

abstract final class MateTypography {
  static const String uiFontFamily = 'Plus Jakarta Sans';
  static const String displayFontFamily = 'Fraunces';
  static const String _contextualAlternates = 'calt';
  static const List<FontFeature> _literalGlyphs = <FontFeature>[
    FontFeature.disable(_contextualAlternates),
  ];

  static TextTheme textTheme(Brightness brightness) {
    final TextTheme base = GoogleFonts.plusJakartaSansTextTheme(
      ThemeData(brightness: brightness).textTheme,
    );

    final TextStyle display = GoogleFonts.fraunces(
      fontWeight: FontWeight.w300,
      color: MateColors.ink,
      fontFeatures: _literalGlyphs,
    );

    return base
        .copyWith(
          displayLarge: display.copyWith(fontSize: 57, height: 1.05),
          displayMedium: display.copyWith(fontSize: 45, height: 1.1),
          displaySmall: display.copyWith(
            fontSize: 36,
            fontWeight: FontWeight.w400,
            height: 1.15,
          ),
          headlineLarge: _ui(fontSize: 32, weight: FontWeight.w700, height: 1.2),
          headlineMedium: _ui(fontSize: 28, weight: FontWeight.w700, height: 1.2),
          headlineSmall: _ui(fontSize: 22, weight: FontWeight.w700, height: 1.2),
          titleLarge: _ui(fontSize: 19, weight: FontWeight.w700, height: 1.25),
          titleMedium: _ui(fontSize: 16, weight: FontWeight.w700, height: 1.3),
          titleSmall: _ui(fontSize: 14, weight: FontWeight.w600, height: 1.3),
          bodyLarge: _ui(
            fontSize: 15,
            weight: FontWeight.w400,
            height: 1.65,
            color: MateColors.inkSecondary,
          ),
          bodyMedium: _ui(
            fontSize: 14,
            weight: FontWeight.w400,
            height: 1.55,
            color: MateColors.inkSecondary,
          ),
          bodySmall: _ui(
            fontSize: 12.5,
            weight: FontWeight.w400,
            height: 1.5,
            color: MateColors.inkTertiary,
          ),
          labelLarge: _ui(fontSize: 15, weight: FontWeight.w700),
          labelMedium: _ui(fontSize: 12, weight: FontWeight.w700),
          labelSmall: _ui(
            fontSize: 11,
            weight: FontWeight.w700,
            color: MateColors.inkTertiary,
          ),
        )
        .apply(
          displayColor: MateColors.ink,
          bodyColor: MateColors.ink,
        );
  }

  static TextStyle wordmark({double fontSize = 64, Color? color}) {
    return GoogleFonts.fraunces(
      fontSize: fontSize,
      fontWeight: FontWeight.w300,
      color: color ?? MateColors.brandGreen,
    );
  }

  static TextStyle _ui({
    required double fontSize,
    required FontWeight weight,
    double? height,
    Color? color,
  }) {
    return GoogleFonts.plusJakartaSans(
      fontSize: fontSize,
      fontWeight: weight,
      height: height,
      color: color ?? MateColors.ink,
      fontFeatures: _literalGlyphs,
    );
  }
}
