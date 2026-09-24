import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:mate/core/auth/auth_controller.dart';
import 'package:mate/core/auth/auth_repository.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mate/core/router/app_router.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/domain/home_overview.dart';
import 'package:mate/features/catalog/domain/lesson_summary.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/catalog/domain/subject_overview.dart';
import 'package:mate/features/catalog/domain/track.dart';
import 'package:mate/features/catalog/domain/track_detail.dart';
import 'package:mate/features/catalog/domain/track_progress.dart';
import 'package:mate/features/catalog/presentation/catalog_providers.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mate/features/lesson/data/lesson_position_repository.dart';
import 'package:mate/features/lesson/data/lesson_repository.dart';
import 'package:mate/features/lesson/domain/full_lesson.dart';
import 'package:mate/features/lesson/domain/lesson_block.dart';
import 'package:mate/features/lesson/domain/lesson_position.dart';
import 'package:mate/features/lesson/presentation/lesson_providers.dart';
import 'package:mate/features/progress/presentation/streak_providers.dart';
import 'package:mocktail/mocktail.dart';

class _MockAuthRepository extends Mock implements AuthRepository {}

class _MockTokenStorage extends Mock implements TokenStorage {}

class _MockLessonRepository extends Mock implements LessonRepository {}

class _MockLessonPositionRepository extends Mock
    implements LessonPositionRepository {}

LessonPositionRepository _stubbedPositionRepo() {
  final _MockLessonPositionRepository repo = _MockLessonPositionRepository();
  when(() => repo.reportReached(any(), any())).thenAnswer((_) async {});
  return repo;
}

const String _subjectId = 's1';
const String _trackId = 't1';
const String _lessonId = 'l1';

const TrackDetail _trackDetail = TrackDetail(
  id: _trackId,
  title: 'Ligações químicas',
  lessons: <LessonSummary>[
    LessonSummary(id: _lessonId, title: 'Ligação iônica'),
  ],
);

const FullLesson _lesson = FullLesson(
  id: _lessonId,
  title: 'Ligação iônica',
  blocks: <LessonBlock>[
    ContentBlock(id: 'blk-0', contentMarkdown: 'Resumo da aula.'),
  ],
);

void main() {
  late _MockAuthRepository authRepository;
  late _MockTokenStorage tokenStorage;
  late _MockLessonRepository lessonRepository;
  late int trackProgressReads;

  Widget appUnder(ProviderContainer container) {
    final GoRouter router = container.read(appRouterProvider);
    return UncontrolledProviderScope(
      container: container,
      child: MaterialApp.router(
        theme: buildMateTheme(),
        routerConfig: router,
      ),
    );
  }

  setUpAll(() => registerFallbackValue(''));

  setUp(() {
    authRepository = _MockAuthRepository();
    tokenStorage = _MockTokenStorage();
    lessonRepository = _MockLessonRepository();
    trackProgressReads = 0;
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => 'access');
  });

  Future<ProviderContainer> signedInContainer() async {
    final ProviderContainer container = ProviderContainer(
      overrides: <Override>[
        authRepositoryProvider.overrideWithValue(authRepository),
        tokenStorageProvider.overrideWithValue(tokenStorage),
        lessonRepositoryProvider.overrideWithValue(lessonRepository),
        streakProvider.overrideWith((Ref ref) async => null),
        homeOverviewProvider.overrideWith(
          (Ref ref) async => const HomeOverview(
            subjects: <SubjectOverview>[
              SubjectOverview(
                subject: Subject(id: _subjectId, name: 'Química'),
                trackCount: 1,
              ),
            ],
          ),
        ),
        subjectsProvider.overrideWith(
          (Ref ref) async => const <Subject>[
            Subject(id: _subjectId, name: 'Química'),
          ],
        ),
        tracksProvider(_subjectId).overrideWith(
          (Ref ref) async => const <Track>[
            Track(id: _trackId, title: 'Ligações químicas'),
          ],
        ),
        trackDetailProvider(_trackId)
            .overrideWith((Ref ref) async => _trackDetail),
        trackProgressProvider(_trackId).overrideWith((Ref ref) async {
          trackProgressReads += 1;
          return const TrackProgress(
            completedLessons: 0,
            totalLessons: 1,
            lessonPercents: <String, int>{},
          );
        }),
        lessonProvider(_lessonId).overrideWith((Ref ref) async => _lesson),
        lessonPositionProvider(_lessonId)
            .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
        lessonPositionRepositoryProvider
            .overrideWithValue(_stubbedPositionRepo()),
      ],
    );
    addTearDown(container.dispose);
    await container.read(authControllerProvider.notifier).init();
    return container;
  }

  testWidgets('drills subject -> tracks -> track -> lesson and back',
      (WidgetTester tester) async {
    final ProviderContainer container = await signedInContainer();
    await tester.pumpWidget(appUnder(container));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('subject-card-$_subjectId')), findsOneWidget);
    await tester.tap(find.byKey(const Key('subject-card-$_subjectId')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('track-card-$_trackId')), findsOneWidget);
    await tester.tap(find.byKey(const Key('track-card-$_trackId')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('lesson-node-$_lessonId')), findsOneWidget);
    await tester.tap(find.byKey(const Key('lesson-node-$_lessonId')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('sheet-continue')), findsOneWidget);
    await tester.tap(find.byKey(const Key('sheet-continue')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('lesson-body')), findsOneWidget);

    await tester.tap(find.byKey(const Key('lesson-close')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('track-trilha')), findsOneWidget);
  });

  testWidgets('completing a lesson pops back and refreshes track progress',
      (WidgetTester tester) async {
    when(() => lessonRepository.completeLesson(_lessonId))
        .thenAnswer((_) async {});

    final ProviderContainer container = await signedInContainer();
    await tester.pumpWidget(appUnder(container));
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('subject-card-$_subjectId')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('track-card-$_trackId')));
    await tester.pumpAndSettle();

    final int readsBeforeLesson = trackProgressReads;

    await tester.tap(find.byKey(const Key('lesson-node-$_lessonId')));
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('sheet-continue')));
    await tester.pumpAndSettle();

    await tester.ensureVisible(find.byKey(const Key('lesson-continue')));
    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    verify(() => lessonRepository.completeLesson(_lessonId)).called(1);
    expect(find.byKey(const Key('celebration-back')), findsOneWidget);

    await tester.tap(find.byKey(const Key('celebration-back')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('track-trilha')), findsOneWidget);
    expect(trackProgressReads, greaterThan(readsBeforeLesson));
  });
}
