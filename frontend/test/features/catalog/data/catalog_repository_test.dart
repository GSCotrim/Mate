import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_client.dart';
import 'package:mate/features/catalog/data/catalog_repository.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/catalog/domain/track.dart';
import 'package:mate/features/catalog/domain/track_detail.dart';
import 'package:mate/features/catalog/domain/track_progress.dart';
import 'package:mocktail/mocktail.dart';

class _MockApiClient extends Mock implements ApiClient {}

void main() {
  late _MockApiClient apiClient;
  late CatalogRepository repository;

  setUp(() {
    apiClient = _MockApiClient();
    repository = CatalogRepository(apiClient: apiClient);
  });

  group('fetchSubjects', () {
    test('gets subjects and maps the list', () async {
      when(() => apiClient.get('subjects')).thenAnswer(
        (_) async => <dynamic>[
          <String, dynamic>{
            'id': 's1',
            'name': 'Química',
            'description': 'desc',
          },
          <String, dynamic>{'id': 's2', 'name': 'Física'},
        ],
      );

      final List<Subject> subjects = await repository.fetchSubjects();

      verify(() => apiClient.get('subjects')).called(1);
      expect(subjects, hasLength(2));
      expect(subjects.first.name, 'Química');
      expect(subjects.last.description, isNull);
    });
  });

  group('fetchTracks', () {
    test('gets tracks for a subject and maps the list', () async {
      when(() => apiClient.get('subjects/s1/tracks')).thenAnswer(
        (_) async => <dynamic>[
          <String, dynamic>{'id': 't1', 'title': 'Base', 'description': null},
        ],
      );

      final List<Track> tracks = await repository.fetchTracks('s1');

      verify(() => apiClient.get('subjects/s1/tracks')).called(1);
      expect(tracks, hasLength(1));
      expect(tracks.first.title, 'Base');
      expect(tracks.first.description, isNull);
    });
  });

  group('fetchTrackDetail', () {
    test('gets a track and maps the detail with lessons', () async {
      when(() => apiClient.get('tracks/t1')).thenAnswer(
        (_) async => <String, dynamic>{
          'id': 't1',
          'title': 'Base',
          'description': null,
          'lessons': <dynamic>[
            <String, dynamic>{'id': 'l1', 'title': 'Aula 1'},
          ],
        },
      );

      final TrackDetail detail = await repository.fetchTrackDetail('t1');

      verify(() => apiClient.get('tracks/t1')).called(1);
      expect(detail.id, 't1');
      expect(detail.lessons, hasLength(1));
      expect(detail.description, isNull);
    });
  });

  group('fetchTrackProgress', () {
    test('gets progress for a track and maps the counts', () async {
      when(() => apiClient.get('tracks/t1/progress')).thenAnswer(
        (_) async => <String, dynamic>{
          'completedLessons': 3,
          'totalLessons': 8,
        },
      );

      final TrackProgress progress = await repository.fetchTrackProgress('t1');

      verify(() => apiClient.get('tracks/t1/progress')).called(1);
      expect(progress.completedLessons, 3);
      expect(progress.totalLessons, 8);
    });
  });
}
