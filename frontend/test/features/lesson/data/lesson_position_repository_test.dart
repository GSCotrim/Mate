import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_client.dart';
import 'package:mate/features/lesson/data/lesson_position_repository.dart';
import 'package:mate/features/lesson/domain/lesson_position.dart';
import 'package:mocktail/mocktail.dart';

class _MockApiClient extends Mock implements ApiClient {}

void main() {
  late _MockApiClient apiClient;
  late LessonPositionRepository repository;

  setUp(() {
    apiClient = _MockApiClient();
    repository = LessonPositionRepository(apiClient: apiClient);
  });

  test('fetchPosition maps the payload', () async {
    when(() => apiClient.get('lessons/l1/position')).thenAnswer(
      (_) async => <String, dynamic>{
        'resumeBlockId': 'b2',
        'blocksReached': 2,
        'totalBlocks': 4,
        'percent': 50,
      },
    );

    final LessonPosition position = await repository.fetchPosition('l1');

    verify(() => apiClient.get('lessons/l1/position')).called(1);
    expect(position.resumeBlockId, 'b2');
    expect(position.percent, 50);
  });

  test('reportReached PUTs the blockId', () async {
    when(() => apiClient.put('lessons/l1/position',
        body: any(named: 'body'))).thenAnswer((_) async => null);

    await repository.reportReached('l1', 'b3');

    verify(() => apiClient.put('lessons/l1/position',
        body: <String, dynamic>{'blockId': 'b3'})).called(1);
  });
}
