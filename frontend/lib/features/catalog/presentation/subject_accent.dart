import 'package:flutter/material.dart';

import '../../../core/theme/mate_colors.dart';

abstract final class SubjectAccent {
  static const Map<String, Color> _byName = <String, Color>{
    'química': MateColors.subjectQuimica,
    'matemática': MateColors.subjectMatematica,
    'física': MateColors.subjectFisica,
    'biologia': MateColors.subjectBiologia,
  };

  static const List<Color> _fallback = <Color>[
    MateColors.subjectMatematica,
    MateColors.subjectFisica,
    MateColors.subjectQuimica,
    MateColors.subjectBiologia,
  ];

  static Color forSubject(String name, int index) {
    final Color? mapped = _byName[name.trim().toLowerCase()];
    if (mapped != null) {
      return mapped;
    }
    return _fallback[index % _fallback.length];
  }

  static String monogram(String name) {
    final String trimmed = name.trim();
    if (trimmed.isEmpty) {
      return '?';
    }
    return trimmed.substring(0, 1).toUpperCase();
  }
}
