import 'dart:convert';
import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/full_lesson.dart';
import 'package:mate/features/lesson/domain/lesson_block.dart';

import '../../interactive_samples.dart';

const String _fixturePath =
    '../backend/src/test/resources/fixtures/lesson-with-interactive-block.json';

void main() {
  test('the backend wire-contract fixture parses into an InteractiveBlock', () {
    final Map<String, dynamic> json =
        jsonDecode(File(_fixturePath).readAsStringSync())
            as Map<String, dynamic>;

    final FullLesson lesson = FullLesson.fromJson(json);

    expect(lesson.id, 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa');
    expect(lesson.blocks, <LessonBlock>[
      const InteractiveBlock(
        id: '0b0e7c58-6f0e-4b53-9f43-2f6f4f4f7a11',
        prompt: 'Arraste o controle e observe como a muda a reta.',
        spec: slopeExplorerSpec,
      ),
    ]);
  });
}
