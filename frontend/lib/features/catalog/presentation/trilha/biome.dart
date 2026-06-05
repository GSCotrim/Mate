import 'package:flutter/material.dart';

@immutable
class Biome {
  const Biome({
    required this.top,
    required this.bottom,
    required this.accent,
  });

  final Color top;
  final Color bottom;
  final Color accent;
}

const List<Biome> kBiomes = <Biome>[
  Biome(
    top: Color(0xFFE4F1E7),
    bottom: Color(0xFFCFE7D6),
    accent: Color(0xFF2D7A4F),
  ),
  Biome(
    top: Color(0xFFF4E9D9),
    bottom: Color(0xFFECDBC2),
    accent: Color(0xFFC1623F),
  ),
  Biome(
    top: Color(0xFFF8F0D8),
    bottom: Color(0xFFF1E4BB),
    accent: Color(0xFFC2952C),
  ),
  Biome(
    top: Color(0xFFE1EFE4),
    bottom: Color(0xFFCCE6D2),
    accent: Color(0xFF2F8A5C),
  ),
  Biome(
    top: Color(0xFFDFEFEC),
    bottom: Color(0xFFC8E5DF),
    accent: Color(0xFF2E8B8B),
  ),
  Biome(
    top: Color(0xFFEBEFE2),
    bottom: Color(0xFFDCE6CD),
    accent: Color(0xFF6E8B4F),
  ),
];
