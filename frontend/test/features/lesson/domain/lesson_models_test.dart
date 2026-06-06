import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/answer_result.dart';
import 'package:mate/features/lesson/domain/exercise.dart';
import 'package:mate/features/lesson/domain/full_lesson.dart';
import 'package:mate/features/lesson/domain/lesson_block.dart';
import 'package:mate/features/lesson/domain/media_ref.dart';

void main() {
  group('LessonBlock.fromJson', () {
    test('parses a CONTENT block', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'type': 'CONTENT',
        'contentMarkdown': r'Water is $H_2O$.',
      };

      final LessonBlock block = LessonBlock.fromJson(json);

      expect(block, isA<ContentBlock>());
      expect((block as ContentBlock).contentMarkdown, r'Water is $H_2O$.');
    });

    test('parses an EXERCISE block with a MULTIPLE_CHOICE exercise', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'type': 'EXERCISE',
        'exercise': <String, dynamic>{
          'id': 'e1',
          'type': 'MULTIPLE_CHOICE',
          'prompt': 'Pick one',
          'options': <dynamic>[
            <String, dynamic>{'id': 'o1', 'text': 'A'},
            <String, dynamic>{'id': 'o2', 'text': 'B'},
          ],
        },
      };

      final LessonBlock block = LessonBlock.fromJson(json);

      expect(block, isA<ExerciseBlock>());
      final Exercise exercise = (block as ExerciseBlock).exercise;
      expect(exercise.type, ExerciseType.multipleChoice);
      expect(exercise.options, hasLength(2));
      expect(exercise.options.first.text, 'A');
    });

    test('parses an EXERCISE_PLACEHOLDER block', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'type': 'EXERCISE_PLACEHOLDER',
      };

      final LessonBlock block = LessonBlock.fromJson(json);

      expect(block, isA<ExercisePlaceholderBlock>());
    });

    test('throws on an unknown block type', () {
      final Map<String, dynamic> json = <String, dynamic>{'type': 'WAT'};

      expect(() => LessonBlock.fromJson(json), throwsArgumentError);
    });
  });

  group('Exercise.fromJson', () {
    test('a WRITTEN exercise has no options when the field is absent', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'id': 'e2',
        'type': 'WRITTEN',
        'prompt': 'Explain bonding',
      };

      final Exercise exercise = Exercise.fromJson(json);

      expect(exercise.type, ExerciseType.written);
      expect(exercise.options, isEmpty);
    });

    test('throws on an unknown exercise type', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'id': 'e3',
        'type': 'ESSAY',
        'prompt': 'x',
      };

      expect(() => Exercise.fromJson(json), throwsArgumentError);
    });
  });

  group('AnswerResult.fromJson', () {
    test('parses correct with explanation and null feedback', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'correct': true,
        'feedback': null,
        'explanation': 'Because ...',
      };

      final AnswerResult result = AnswerResult.fromJson(json);

      expect(result.correct, isTrue);
      expect(result.feedback, isNull);
      expect(result.explanation, 'Because ...');
    });

    test('parses wrong with feedback and missing explanation', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'correct': false,
        'feedback': 'Common mistake',
      };

      final AnswerResult result = AnswerResult.fromJson(json);

      expect(result.correct, isFalse);
      expect(result.feedback, 'Common mistake');
      expect(result.explanation, isNull);
    });
  });

  group('FullLesson.fromJson', () {
    test('parses interleaved content and exercise blocks in order', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'id': 'l1',
        'title': 'Ligações químicas',
        'description': null,
        'blocks': <dynamic>[
          <String, dynamic>{'type': 'CONTENT', 'contentMarkdown': 'Intro'},
          <String, dynamic>{
            'type': 'EXERCISE',
            'exercise': <String, dynamic>{
              'id': 'e1',
              'type': 'MULTIPLE_CHOICE',
              'prompt': 'Q?',
              'options': <dynamic>[
                <String, dynamic>{'id': 'o1', 'text': 'A'},
              ],
            },
          },
        ],
      };

      final FullLesson lesson = FullLesson.fromJson(json);

      expect(lesson.id, 'l1');
      expect(lesson.description, isNull);
      expect(lesson.blocks, hasLength(2));
      expect(lesson.blocks[0], isA<ContentBlock>());
      expect(lesson.blocks[1], isA<ExerciseBlock>());
    });

    test('parses the media array into a map keyed by key', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'id': 'l1',
        'title': 'Com mídia',
        'blocks': <dynamic>[],
        'media': <dynamic>[
          <String, dynamic>{
            'key': 'media/a.svg',
            'url': 'https://bucket/a.svg',
            'contentType': 'image/svg+xml',
            'altText': 'A',
            'width': 100,
            'height': 50,
          },
          <String, dynamic>{
            'key': 'media/b.png',
            'url': 'https://bucket/b.png',
            'contentType': 'image/png',
            'altText': 'B',
          },
        ],
      };

      final FullLesson lesson = FullLesson.fromJson(json);

      expect(lesson.media, hasLength(2));
      expect(lesson.media['media/a.svg'], isA<MediaRef>());
      expect(lesson.media['media/a.svg']!.contentType, 'image/svg+xml');
      expect(lesson.media['media/b.png']!.width, isNull);
    });

    test('defaults media to an empty map when the field is absent', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'id': 'l1',
        'title': 'Sem mídia',
        'blocks': <dynamic>[],
      };

      final FullLesson lesson = FullLesson.fromJson(json);

      expect(lesson.media, isEmpty);
    });

    test('parses the tags array when present', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'id': 'l1',
        'title': 'Com tags',
        'blocks': <dynamic>[],
        'tags': <dynamic>['Química geral', 'ENEM'],
      };

      final FullLesson lesson = FullLesson.fromJson(json);

      expect(lesson.tags, <String>['Química geral', 'ENEM']);
    });

    test('defaults tags to an empty list when the field is absent', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'id': 'l1',
        'title': 'Sem tags',
        'blocks': <dynamic>[],
      };

      final FullLesson lesson = FullLesson.fromJson(json);

      expect(lesson.tags, isEmpty);
    });
  });
}
