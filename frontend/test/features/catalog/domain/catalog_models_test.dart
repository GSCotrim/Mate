import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/catalog/domain/lesson_summary.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/catalog/domain/track.dart';
import 'package:mate/features/catalog/domain/track_detail.dart';
import 'package:mate/features/catalog/domain/track_progress.dart';

Map<String, dynamic> _json(Map<String, dynamic> value) => value;

void main() {
  group('Subject.fromJson', () {
    test('parses all fields', () {
      final Subject subject = Subject.fromJson(_json(<String, dynamic>{
        'id': 's1',
        'name': 'Química',
        'description': 'A matéria',
      }));

      expect(subject.id, 's1');
      expect(subject.name, 'Química');
      expect(subject.description, 'A matéria');
    });

    test('tolerates a null description', () {
      final Subject subject = Subject.fromJson(_json(<String, dynamic>{
        'id': 's1',
        'name': 'Química',
        'description': null,
      }));

      expect(subject.description, isNull);
    });

    test('tolerates a missing description', () {
      final Subject subject = Subject.fromJson(_json(<String, dynamic>{
        'id': 's1',
        'name': 'Química',
      }));

      expect(subject.description, isNull);
    });
  });

  group('Track.fromJson', () {
    test('parses all fields', () {
      final Track track = Track.fromJson(_json(<String, dynamic>{
        'id': 't1',
        'title': 'Química — base',
        'description': 'Trilha base',
      }));

      expect(track.id, 't1');
      expect(track.title, 'Química — base');
      expect(track.description, 'Trilha base');
    });

    test('tolerates a null description', () {
      final Track track = Track.fromJson(_json(<String, dynamic>{
        'id': 't1',
        'title': 'Química — base',
        'description': null,
      }));

      expect(track.description, isNull);
    });
  });

  group('LessonSummary.fromJson', () {
    test('parses id and title', () {
      final LessonSummary lesson = LessonSummary.fromJson(_json(<String, dynamic>{
        'id': 'l1',
        'title': 'Ligações químicas',
      }));

      expect(lesson.id, 'l1');
      expect(lesson.title, 'Ligações químicas');
    });
  });

  group('TrackDetail.fromJson', () {
    test('parses nested lessons', () {
      final TrackDetail detail = TrackDetail.fromJson(_json(<String, dynamic>{
        'id': 't1',
        'title': 'Química — base',
        'description': null,
        'lessons': <dynamic>[
          <String, dynamic>{'id': 'l1', 'title': 'Aula 1'},
          <String, dynamic>{'id': 'l2', 'title': 'Aula 2'},
        ],
      }));

      expect(detail.id, 't1');
      expect(detail.description, isNull);
      expect(detail.lessons, hasLength(2));
      expect(detail.lessons.first.title, 'Aula 1');
    });

    test('tolerates missing lessons as an empty list', () {
      final TrackDetail detail = TrackDetail.fromJson(_json(<String, dynamic>{
        'id': 't1',
        'title': 'Química — base',
      }));

      expect(detail.lessons, isEmpty);
    });
  });

  group('TrackProgress.fromJson', () {
    test('parses counts', () {
      final TrackProgress progress =
          TrackProgress.fromJson(_json(<String, dynamic>{
        'completedLessons': 3,
        'totalLessons': 8,
      }));

      expect(progress.completedLessons, 3);
      expect(progress.totalLessons, 8);
    });
  });
}
