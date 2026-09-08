import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_client.dart';
import 'package:mate/features/lesson/data/lesson_repository.dart';
import 'package:mate/features/lesson/domain/answer_result.dart';
import 'package:mate/features/lesson/domain/exercise.dart';
import 'package:mate/features/lesson/domain/full_lesson.dart';
import 'package:mate/features/lesson/domain/lesson_block.dart';
import 'package:mocktail/mocktail.dart';

class _MockApiClient extends Mock implements ApiClient {}

void main() {
  late _MockApiClient apiClient;
  late LessonRepository repository;

  setUp(() {
    apiClient = _MockApiClient();
    repository = LessonRepository(apiClient: apiClient);
  });

  group('fetchLesson', () {
    test('gets the lesson and maps interleaved blocks', () async {
      when(() => apiClient.get('lessons/l1')).thenAnswer(
        (_) async => <String, dynamic>{
          'id': 'l1',
          'title': 'Ligações',
          'blocks': <dynamic>[
            <String, dynamic>{
              'id': 'blk-0',
              'type': 'CONTENT',
              'contentMarkdown': 'Hi',
            },
            <String, dynamic>{
              'id': 'blk-1',
              'type': 'EXERCISE',
              'exercise': <String, dynamic>{
                'id': 'e1',
                'type': 'WRITTEN',
                'prompt': 'Q?',
              },
            },
          ],
        },
      );

      final FullLesson lesson = await repository.fetchLesson('l1');

      verify(() => apiClient.get('lessons/l1')).called(1);
      expect(lesson.blocks, hasLength(2));
      expect(lesson.blocks[0], isA<ContentBlock>());
      expect(
        (lesson.blocks[1] as ExerciseBlock).exercise.type,
        ExerciseType.written,
      );
    });
  });

  group('submitAnswer', () {
    test('posts optionId for a multiple-choice answer', () async {
      when(
        () => apiClient.post(
          'exercises/e1/answer',
          body: <String, dynamic>{'optionId': 'o2'},
        ),
      ).thenAnswer(
        (_) async => <String, dynamic>{
          'correct': true,
          'explanation': 'Yes',
        },
      );

      final AnswerResult result =
          await repository.submitAnswer('e1', optionId: 'o2');

      verify(
        () => apiClient.post(
          'exercises/e1/answer',
          body: <String, dynamic>{'optionId': 'o2'},
        ),
      ).called(1);
      expect(result.correct, isTrue);
      expect(result.explanation, 'Yes');
    });

    test('posts answer text for a written answer', () async {
      when(
        () => apiClient.post(
          'exercises/e2/answer',
          body: <String, dynamic>{'answer': 'covalent'},
        ),
      ).thenAnswer(
        (_) async => <String, dynamic>{'correct': false},
      );

      final AnswerResult result =
          await repository.submitAnswer('e2', answer: 'covalent');

      verify(
        () => apiClient.post(
          'exercises/e2/answer',
          body: <String, dynamic>{'answer': 'covalent'},
        ),
      ).called(1);
      expect(result.correct, isFalse);
      expect(result.feedback, isNull);
    });
  });

  group('completeLesson', () {
    test('posts to the complete endpoint with no body', () async {
      when(() => apiClient.post('lessons/l1/complete'))
          .thenAnswer((_) async => null);

      await repository.completeLesson('l1');

      verify(() => apiClient.post('lessons/l1/complete')).called(1);
    });
  });
}
