import 'package:flutter_test/flutter_test.dart';
import 'package:mate/demo/demo_repositories.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/lesson/domain/full_lesson.dart';

void main() {
  group('FakeCatalogRepository', () {
    test('lists all 11 ENEM subjects', () async {
      final List<Subject> subjects =
          await FakeCatalogRepository().fetchSubjects();

      expect(subjects, hasLength(11));
      expect(
        subjects.map((Subject subject) => subject.name),
        containsAll(<String>[
          'Química',
          'Matemática',
          'Física',
          'Biologia',
          'Língua Portuguesa',
          'História Geral',
          'História do Brasil',
          'Geografia Geral',
          'Geografia do Brasil',
          'Sociologia',
          'Filosofia',
        ]),
      );
    });
  });

  group('FakeLessonRepository', () {
    test('sample lesson carries tags and summary', () async {
      final FullLesson lesson =
          await FakeLessonRepository().fetchLesson('aula-1-fundamentos');

      expect(lesson.tags, isNotEmpty);
      expect(lesson.summary, isNotEmpty);
    });
  });
}
