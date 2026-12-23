import 'dart:io';

import 'package:flutter_test/flutter_test.dart';

void main() {
  test('no file under domain/interactive imports Flutter or dart:ui', () {
    final Directory directory =
        Directory('lib/features/lesson/domain/interactive');
    final RegExp forbiddenImport =
        RegExp(r'''^\s*import\s+['"](package:flutter|dart:ui)''');

    final List<File> sources = directory
        .listSync(recursive: true)
        .whereType<File>()
        .where((File file) => file.path.endsWith('.dart'))
        .toList();
    final List<String> offenders = <String>[
      for (final File source in sources)
        if (source.readAsLinesSync().any(forbiddenImport.hasMatch)) source.path,
    ];

    expect(sources, isNotEmpty);
    expect(offenders, isEmpty);
  });
}
