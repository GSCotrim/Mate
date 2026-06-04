import 'package:flutter/material.dart';

import 'mate_colors.dart';
import 'mate_semantic_colors.dart';
import 'mate_typography.dart';

ThemeData buildMateTheme() {
  const ColorScheme colorScheme = ColorScheme(
    brightness: Brightness.light,
    primary: MateColors.brandGreen,
    onPrimary: MateColors.white,
    primaryContainer: MateColors.brandGreenLight,
    onPrimaryContainer: MateColors.brandGreenDark,
    secondary: MateColors.gold,
    onSecondary: MateColors.brandGreenDark,
    secondaryContainer: Color(0xFFFEF9E7),
    onSecondaryContainer: MateColors.goldOnSurface,
    tertiary: MateColors.terracotta,
    onTertiary: MateColors.white,
    tertiaryContainer: MateColors.terracottaSurface,
    onTertiaryContainer: MateColors.terracottaOnSurface,
    error: MateColors.terracotta,
    onError: MateColors.white,
    errorContainer: MateColors.terracottaSurface,
    onErrorContainer: MateColors.terracottaOnSurface,
    surface: MateColors.white,
    onSurface: MateColors.ink,
    surfaceContainerLowest: MateColors.white,
    surfaceContainerLow: MateColors.cream,
    surfaceContainer: MateColors.cream,
    surfaceContainerHigh: MateColors.cream,
    surfaceContainerHighest: MateColors.cream,
    onSurfaceVariant: MateColors.inkSecondary,
    outline: MateColors.inkTertiary,
    outlineVariant: MateColors.hairline,
    shadow: MateColors.ink,
    scrim: MateColors.ink,
    inverseSurface: MateColors.ink,
    onInverseSurface: MateColors.cream,
    inversePrimary: MateColors.brandGreenLight,
  );

  return ThemeData(
    useMaterial3: true,
    colorScheme: colorScheme,
    scaffoldBackgroundColor: MateColors.cream,
    textTheme: MateTypography.textTheme(Brightness.light),
    fontFamily: MateTypography.uiFontFamily,
    dividerColor: MateColors.hairline,
    extensions: const <ThemeExtension<dynamic>>[
      MateSemanticColors.light,
    ],
  );
}
