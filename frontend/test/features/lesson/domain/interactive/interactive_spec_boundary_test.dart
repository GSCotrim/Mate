import 'dart:io';

import 'package:flutter_test/flutter_test.dart';

const String _sourcePath =
    'lib/features/lesson/domain/interactive/interactive_spec.dart';
const String _baseDeclarationStart = 'sealed class InteractiveSpec';
const String _declarationEnd = '\n}\n';
const String _singleDispatch = 'static InteractiveSpecReading read(';
const String _nextDeclaration = 'class FunctionExplorerSpec';

String _baseDeclaration() {
  final String source = File(_sourcePath).readAsStringSync();
  final int start = source.indexOf(_baseDeclarationStart);
  final int end = source.indexOf(_declarationEnd, start);
  return source.substring(start, end);
}

void main() {
  test(
    'the base declaration knows kinds but nothing about their parameters',
    () {
      final RegExp kindSpecificKnowledge = RegExp(
        'family|coefficient|viewport|FUNCTION_EXPLORER',
        caseSensitive: false,
      );

      final String baseDeclaration = _baseDeclaration();

      expect(baseDeclaration, startsWith(_baseDeclarationStart));
      expect(baseDeclaration, contains(_singleDispatch));
      expect(baseDeclaration, isNot(contains(_nextDeclaration)));
      expect(
        kindSpecificKnowledge
            .allMatches(baseDeclaration)
            .map((RegExpMatch match) => match.group(0)),
        isEmpty,
      );
    },
  );
}
