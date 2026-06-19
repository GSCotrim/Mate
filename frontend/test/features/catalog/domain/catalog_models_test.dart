import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/catalog/domain/home_overview.dart';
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

  group('HomeOverview.fromJson', () {
    test('parses subjects with zero progress; completedLessons=0 means not started', () {
      final HomeOverview overview = HomeOverview.fromJson(_json(<String, dynamic>{
        'subjects': <dynamic>[
          <String, dynamic>{
            'id': 's1',
            'name': 'Química',
            'description': 'desc',
            'trackCount': 3,
            'completedLessons': 0,
            'totalLessons': 10,
          },
        ],
        'resumeTarget': null,
      }));

      expect(overview.subjects, hasLength(1));
      expect(overview.subjects.first.subject.id, 's1');
      expect(overview.subjects.first.subject.name, 'Química');
      expect(overview.subjects.first.trackCount, 3);
      expect(overview.subjects.first.completedLessons, 0);
      expect(overview.subjects.first.totalLessons, 10);
      expect(overview.subjects.first.inProgress, isFalse);
      expect(overview.resumeTarget, isNull);
    });

    test('parses subjects with progress and a resumeTarget', () {
      final HomeOverview overview = HomeOverview.fromJson(_json(<String, dynamic>{
        'subjects': <dynamic>[
          <String, dynamic>{
            'id': 's1',
            'name': 'Química',
            'description': null,
            'trackCount': 2,
            'completedLessons': 3,
            'totalLessons': 8,
          },
        ],
        'resumeTarget': <String, dynamic>{
          'subjectName': 'Química',
          'trackTitle': 'Base',
          'lessonId': 'l4',
          'lessonTitle': 'Aula 4',
          'completedLessons': 3,
          'totalLessons': 8,
        },
      }));

      expect(overview.subjects.first.completedLessons, 3);
      expect(overview.subjects.first.totalLessons, 8);
      expect(overview.resumeTarget, isNotNull);
      expect(overview.resumeTarget!.lessonId, 'l4');
      expect(overview.resumeTarget!.trackTitle, 'Base');
    });

    test('parses an empty subjects list with null resumeTarget', () {
      final HomeOverview overview = HomeOverview.fromJson(_json(<String, dynamic>{
        'subjects': <dynamic>[],
        'resumeTarget': null,
      }));

      expect(overview.subjects, isEmpty);
      expect(overview.resumeTarget, isNull);
    });
  });
}
