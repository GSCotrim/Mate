import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/domain/answer_result.dart';
import 'package:mate/features/lesson/domain/exercise.dart';
import 'package:mate/features/lesson/domain/full_lesson.dart';
import 'package:mate/features/lesson/domain/lesson_block.dart';
import 'package:mate/features/lesson/domain/lesson_position.dart';
import 'package:mate/features/lesson/domain/media_ref.dart';
import 'package:mate/features/lesson/domain/unsupported_block_cause.dart';

import '../interactive_samples.dart';

void main() {
  group('LessonBlock.fromJson', () {
    test('parses a CONTENT block', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'id': 'blk-0',
        'type': 'CONTENT',
        'contentMarkdown': r'Water is $H_2O$.',
      };

      final LessonBlock block = LessonBlock.fromJson(json);

      expect(block, isA<ContentBlock>());
      expect((block as ContentBlock).contentMarkdown, r'Water is $H_2O$.');
    });

    test('parses an EXERCISE block with a MULTIPLE_CHOICE exercise', () {
      final Map<String, dynamic> json = <String, dynamic>{
        'id': 'blk-0',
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
        'id': 'blk-0',
        'type': 'EXERCISE_PLACEHOLDER',
      };

      final LessonBlock block = LessonBlock.fromJson(json);

      expect(block, isA<ExercisePlaceholderBlock>());
    });

    test('an unknown block type gives an unrecognised UnsupportedBlock', () {
      final LessonBlock block = LessonBlock.fromJson(<String, dynamic>{
        'id': 'blk-0',
        'type': 'WAT',
      });

      expect(
        block,
        const UnsupportedBlock(
          id: 'blk-0',
          cause: UnsupportedBlockCause.unrecognised,
        ),
      );
    });

    test('a missing, null or non-string type gives an unrecognised '
        'UnsupportedBlock', () {
      const UnsupportedBlock expected = UnsupportedBlock(
        id: 'blk-0',
        cause: UnsupportedBlockCause.unrecognised,
      );

      expect(LessonBlock.fromJson(<String, dynamic>{'id': 'blk-0'}), expected);
      expect(
        LessonBlock.fromJson(<String, dynamic>{'id': 'blk-0', 'type': null}),
        expected,
      );
      expect(
        LessonBlock.fromJson(<String, dynamic>{'id': 'blk-0', 'type': 7}),
        expected,
      );
    });

    test('a block without id still throws', () {
      expect(
        () => LessonBlock.fromJson(<String, dynamic>{'type': 'WAT'}),
        throwsA(isA<TypeError>()),
      );
      expect(
        () => LessonBlock.fromJson(<String, dynamic>{'type': 'INTERACTIVE'}),
        throwsA(isA<TypeError>()),
      );
    });

    test('UnsupportedBlock equality includes the cause', () {
      expect(
        const UnsupportedBlock(
          id: 'blk-0',
          cause: UnsupportedBlockCause.unrecognised,
        ),
        isNot(
          const UnsupportedBlock(
            id: 'blk-0',
            cause: UnsupportedBlockCause.malformedSpec,
          ),
        ),
      );
    });

    test('parses an INTERACTIVE block with a prompt', () {
      final LessonBlock block = LessonBlock.fromJson(<String, dynamic>{
        'id': 'blk-0',
        'type': 'INTERACTIVE',
        'interactive': slopeExplorerJson(),
      });

      expect(
        block,
        const InteractiveBlock(
          id: 'blk-0',
          prompt: 'Arraste o controle.',
          spec: slopeExplorerSpec,
        ),
      );
    });

    test('an absent or null prompt gives an InteractiveBlock without prompt',
        () {
      const InteractiveBlock expected =
          InteractiveBlock(id: 'blk-0', spec: slopeExplorerSpec);

      expect(
        LessonBlock.fromJson(<String, dynamic>{
          'id': 'blk-0',
          'type': 'INTERACTIVE',
          'interactive': slopeExplorerJson()..remove('prompt'),
        }),
        expected,
      );
      expect(
        LessonBlock.fromJson(<String, dynamic>{
          'id': 'blk-0',
          'type': 'INTERACTIVE',
          'interactive': slopeExplorerJson()..['prompt'] = null,
        }),
        expected,
      );
    });

    test('an unknown kind or family gives an unrecognised UnsupportedBlock',
        () {
      final Map<String, dynamic> unknownFamily = slopeExplorerJson();
      (unknownFamily['parameters'] as Map<String, dynamic>)['family'] =
          'QUADRATIC';
      const UnsupportedBlock expected = UnsupportedBlock(
        id: 'blk-0',
        cause: UnsupportedBlockCause.unrecognised,
      );

      expect(
        LessonBlock.fromJson(<String, dynamic>{
          'id': 'blk-0',
          'type': 'INTERACTIVE',
          'interactive': slopeExplorerJson()..['kind'] = 'UNIT_CIRCLE',
        }),
        expected,
      );
      expect(
        LessonBlock.fromJson(<String, dynamic>{
          'id': 'blk-0',
          'type': 'INTERACTIVE',
          'interactive': unknownFamily,
        }),
        expected,
      );
      expect(
        LessonBlock.fromJson(<String, dynamic>{
          'id': 'blk-0',
          'type': 'INTERACTIVE',
        }),
        expected,
      );
    });

    test('a known kind and family that does not parse gives a malformedSpec '
        'UnsupportedBlock', () {
      final Map<String, dynamic> withoutViewport = slopeExplorerJson();
      (withoutViewport['parameters'] as Map<String, dynamic>).remove('viewport');
      const UnsupportedBlock expected = UnsupportedBlock(
        id: 'blk-0',
        cause: UnsupportedBlockCause.malformedSpec,
      );

      expect(
        LessonBlock.fromJson(<String, dynamic>{
          'id': 'blk-0',
          'type': 'INTERACTIVE',
          'interactive': withoutViewport,
        }),
        expected,
      );
      expect(
        LessonBlock.fromJson(<String, dynamic>{
          'id': 'blk-0',
          'type': 'INTERACTIVE',
          'interactive': slopeExplorerJson()..['prompt'] = 7,
        }),
        expected,
      );
    });

    test('LessonBlock.fromJson parses the block id', () {
      final LessonBlock block = LessonBlock.fromJson(<String, dynamic>{
        'id': 'b-1',
        'type': 'CONTENT',
        'contentMarkdown': 'Hi',
      });
      expect(block.id, 'b-1');
      expect(block, isA<ContentBlock>());
    });

    test('LessonBlock.fromJson parses a placeholder id', () {
      final LessonBlock block = LessonBlock.fromJson(<String, dynamic>{
        'id': 'b-2',
        'type': 'EXERCISE_PLACEHOLDER',
      });
      expect(block.id, 'b-2');
      expect(block, isA<ExercisePlaceholderBlock>());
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
          <String, dynamic>{
            'id': 'blk-0',
            'type': 'CONTENT',
            'contentMarkdown': 'Intro',
          },
          <String, dynamic>{
            'id': 'blk-1',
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

  group('LessonPosition.fromJson', () {
    test('LessonPosition.fromJson parses the payload', () {
      final LessonPosition p = LessonPosition.fromJson(<String, dynamic>{
        'resumeBlockId': 'b3',
        'blocksReached': 3,
        'totalBlocks': 5,
        'percent': 60,
      });
      expect(p.resumeBlockId, 'b3');
      expect(p.blocksReached, 3);
      expect(p.totalBlocks, 5);
      expect(p.percent, 60);
    });

    test('LessonPosition.fromJson defaults missing fields', () {
      final LessonPosition p =
          LessonPosition.fromJson(<String, dynamic>{});
      expect(p.resumeBlockId, isNull);
      expect(p.blocksReached, 0);
      expect(p.totalBlocks, 0);
      expect(p.percent, 0);
    });

    test('LessonPosition.notStarted is empty', () {
      const LessonPosition p = LessonPosition.notStarted();
      expect(p.resumeBlockId, isNull);
      expect(p.blocksReached, 0);
      expect(p.totalBlocks, 0);
      expect(p.percent, 0);
    });
  });
}
