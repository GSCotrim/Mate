import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_client.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/features/progress/data/progress_repository.dart';
import 'package:mate/features/progress/domain/streak.dart';
import 'package:mocktail/mocktail.dart';

class _MockApiClient extends Mock implements ApiClient {}

void main() {
  late _MockApiClient apiClient;
  late ProgressRepository repository;

  setUp(() {
    apiClient = _MockApiClient();
    repository = ProgressRepository(apiClient: apiClient);
  });

  group('fetchStreak', () {
    test('returns a Streak on 200', () async {
      when(() => apiClient.get('me/streak')).thenAnswer(
        (_) async => <String, dynamic>{
          'currentStreak': 7,
          'longestStreak': 12,
          'lastActivityDate': '2026-06-04',
        },
      );

      final Streak? streak = await repository.fetchStreak();

      verify(() => apiClient.get('me/streak')).called(1);
      expect(streak, isNotNull);
      expect(streak!.currentStreak, 7);
      expect(streak.longestStreak, 12);
    });

    test('returns null when the feature flag is off (404)', () async {
      when(() => apiClient.get('me/streak'))
          .thenThrow(const NotFoundException());

      final Streak? streak = await repository.fetchStreak();

      expect(streak, isNull);
    });

    test('rethrows other API errors', () async {
      when(() => apiClient.get('me/streak'))
          .thenThrow(const NetworkException());

      expect(repository.fetchStreak(), throwsA(isA<NetworkException>()));
    });
  });
}
