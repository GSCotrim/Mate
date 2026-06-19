import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/catalog/data/catalog_repository.dart';
import 'package:mate/features/catalog/domain/home_overview.dart';
import 'package:mate/features/catalog/domain/resume_target.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/catalog/domain/subject_overview.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mocktail/mocktail.dart';

class _MockCatalogRepository extends Mock implements CatalogRepository {}

const HomeOverview _homeOverview = HomeOverview(
  subjects: <SubjectOverview>[
    SubjectOverview(
      subject: Subject(id: 's1', name: 'Química'),
      trackCount: 2,
      completedLessons: 3,
      totalLessons: 8,
    ),
  ],
  resumeTarget: ResumeTarget(
    subjectName: 'Química',
    trackTitle: 'Base',
    lessonId: 'l4',
    lessonTitle: 'Aula 4',
    completedLessons: 3,
    totalLessons: 8,
  ),
);

ProviderContainer _containerWith(_MockCatalogRepository repository) {
  return ProviderContainer(
    overrides: <Override>[
      catalogRepositoryProvider.overrideWithValue(repository),
    ],
  );
}

void main() {
  late _MockCatalogRepository repository;

  setUp(() {
    repository = _MockCatalogRepository();
  });

  group('homeOverviewProvider', () {
    test('calls fetchHomeOverview exactly once and returns the result', () async {
      when(() => repository.fetchHomeOverview())
          .thenAnswer((_) async => _homeOverview);

      final ProviderContainer container = _containerWith(repository);
      addTearDown(container.dispose);

      final HomeOverview result =
          await container.read(homeOverviewProvider.future);

      verify(() => repository.fetchHomeOverview()).called(1);
      expect(result.subjects, hasLength(1));
      expect(result.subjects.first.subject.id, 's1');
      expect(result.resumeTarget, isNotNull);
    });

    test('does NOT call fetchSubjects or fetchTracks', () async {
      when(() => repository.fetchHomeOverview())
          .thenAnswer((_) async => _homeOverview);

      final ProviderContainer container = _containerWith(repository);
      addTearDown(container.dispose);

      await container.read(homeOverviewProvider.future);

      verifyNever(() => repository.fetchSubjects());
      verifyNever(() => repository.fetchTracks(any()));
    });
  });

  group('subjectOverviewsProvider', () {
    test('derives from homeOverviewProvider — returns subjects', () async {
      when(() => repository.fetchHomeOverview())
          .thenAnswer((_) async => _homeOverview);

      final ProviderContainer container = _containerWith(repository);
      addTearDown(container.dispose);

      final List<SubjectOverview> subjects =
          await container.read(subjectOverviewsProvider.future);

      expect(subjects, hasLength(1));
      expect(subjects.first.subject.id, 's1');
      verify(() => repository.fetchHomeOverview()).called(1);
    });
  });

  group('resumeTargetProvider', () {
    test('derives from homeOverviewProvider — returns resumeTarget', () async {
      when(() => repository.fetchHomeOverview())
          .thenAnswer((_) async => _homeOverview);

      final ProviderContainer container = _containerWith(repository);
      addTearDown(container.dispose);

      final ResumeTarget? resumeTarget =
          await container.read(resumeTargetProvider.future);

      expect(resumeTarget, isNotNull);
      expect(resumeTarget!.lessonId, 'l4');
      verify(() => repository.fetchHomeOverview()).called(1);
    });

    test('returns null when resumeTarget is absent', () async {
      when(() => repository.fetchHomeOverview()).thenAnswer(
        (_) async => const HomeOverview(subjects: <SubjectOverview>[]),
      );

      final ProviderContainer container = _containerWith(repository);
      addTearDown(container.dispose);

      final ResumeTarget? resumeTarget =
          await container.read(resumeTargetProvider.future);

      expect(resumeTarget, isNull);
    });
  });
}
