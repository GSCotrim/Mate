import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mate/demo/demo_repositories.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/lesson/domain/full_lesson.dart';
import 'package:mate/features/lesson/domain/lesson_block.dart';
import 'package:mate/features/lesson/domain/media_ref.dart';
import 'package:mocktail/mocktail.dart';

class _MockSecureStorage extends Mock implements FlutterSecureStorage {}

void main() {
  group('FakeAuthRepository', () {
    test('signInWithGoogle stores demo tokens and returns true', () async {
      final _MockSecureStorage secureStorage = _MockSecureStorage();
      final Map<String, String> store = <String, String>{};
      when(() => secureStorage.write(
            key: any(named: 'key'),
            value: any(named: 'value'),
          )).thenAnswer((Invocation invocation) async {
        store[invocation.namedArguments[#key] as String] =
            invocation.namedArguments[#value] as String;
      });
      when(() => secureStorage.read(key: any(named: 'key')))
          .thenAnswer((Invocation invocation) async =>
              store[invocation.namedArguments[#key] as String]);
      final TokenStorage storage =
          TokenStorage(secureStorage: secureStorage);
      final FakeAuthRepository repository =
          FakeAuthRepository(tokenStorage: storage);

      final bool result = await repository.signInWithGoogle();

      expect(result, isTrue);
      expect(await storage.readAccess(), isNotEmpty);
    });
  });

  group('FakeCatalogRepository', () {
    test('lists the demo subjects with their names', () async {
      final List<Subject> subjects =
          await FakeCatalogRepository().fetchSubjects();

      expect(subjects, isNotEmpty);
      expect(
        subjects.map((Subject subject) => subject.name),
        containsAll(<String>[
          'Química',
          'Matemática',
          'Física',
          'Biologia',
        ]),
      );
    });
  });

  group('FakeLessonRepository', () {
    test('sample lesson carries a summary', () async {
      final FullLesson lesson =
          await FakeLessonRepository().fetchLesson('aula-1-fundamentos');

      expect(lesson.summary, isNotEmpty);
    });

    test('sample lesson carries a media manifest', () async {
      final FullLesson lesson =
          await FakeLessonRepository().fetchLesson('aula-1-fundamentos');

      expect(lesson.media, isNotEmpty);
      for (final MapEntry<String, MediaRef> entry in lesson.media.entries) {
        expect(entry.key, entry.value.key);
        expect(entry.value.url, isNotEmpty);
        expect(entry.value.contentType, isNotEmpty);
      }
    });

    test('sample lesson references a media key via mate-media in markdown',
        () async {
      final FullLesson lesson =
          await FakeLessonRepository().fetchLesson('aula-1-fundamentos');

      final String allMarkdown = lesson.blocks
          .whereType<ContentBlock>()
          .map((ContentBlock block) => block.contentMarkdown)
          .join('\n');

      for (final String key in lesson.media.keys) {
        expect(allMarkdown, contains('mate-media:$key'));
      }
    });
  });
}
