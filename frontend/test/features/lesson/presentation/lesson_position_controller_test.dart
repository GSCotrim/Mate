import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/observability/error_reporter.dart';
import 'package:mate/features/catalog/data/catalog_repository.dart';
import 'package:mate/features/catalog/domain/home_overview.dart';
import 'package:mate/features/catalog/domain/track_progress.dart';
import 'package:mate/features/catalog/presentation/catalog_providers.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mate/features/lesson/data/lesson_position_repository.dart';
import 'package:mate/features/lesson/presentation/lesson_providers.dart';
import 'package:mocktail/mocktail.dart';

class _MockLessonPositionRepository extends Mock
    implements LessonPositionRepository {}

class _MockCatalogRepository extends Mock implements CatalogRepository {}

class _RecordingErrorReporter implements ErrorReporter {
  final List<Object> reportedErrors = <Object>[];

  @override
  void report(Object error, StackTrace stackTrace) {
    reportedErrors.add(error);
  }
}

const String _lessonId = 'l1';
const String _blockId = 'blk-1';
const String _trackId = 't1';

ProviderContainer _container({
  required LessonPositionRepository positionRepository,
  required CatalogRepository catalogRepository,
  required ErrorReporter errorReporter,
}) {
  final ProviderContainer container = ProviderContainer(
    overrides: <Override>[
      lessonPositionRepositoryProvider.overrideWithValue(positionRepository),
      catalogRepositoryProvider.overrideWithValue(catalogRepository),
      errorReporterProvider.overrideWithValue(errorReporter),
    ],
  );
  addTearDown(container.dispose);
  return container;
}

void main() {
  setUpAll(() => registerFallbackValue(''));

  late _MockCatalogRepository catalogRepository;

  setUp(() {
    catalogRepository = _MockCatalogRepository();
    when(() => catalogRepository.fetchTrackProgress(any())).thenAnswer(
      (_) async => const TrackProgress(
        completedLessons: 0,
        totalLessons: 3,
        lessonPercents: <String, int>{},
      ),
    );
    when(() => catalogRepository.fetchHomeOverview())
        .thenAnswer((_) async => const HomeOverview(subjects: []));
  });

  test('report success invalidates trackProgressProvider family-wide',
      () async {
    final _MockLessonPositionRepository positionRepository =
        _MockLessonPositionRepository();
    when(() => positionRepository.reportReached(any(), any()))
        .thenAnswer((_) async {});
    final _RecordingErrorReporter errorReporter = _RecordingErrorReporter();

    final ProviderContainer container = _container(
      positionRepository: positionRepository,
      catalogRepository: catalogRepository,
      errorReporter: errorReporter,
    );

    container.listen(
      trackProgressProvider(_trackId),
      (AsyncValue<TrackProgress>? previous, AsyncValue<TrackProgress> next) {},
    );
    await container.read(trackProgressProvider(_trackId).future);

    await container
        .read(lessonPositionControllerProvider(_lessonId).notifier)
        .report(_blockId);

    await container.read(trackProgressProvider(_trackId).future);

    verify(() => positionRepository.reportReached(_lessonId, _blockId))
        .called(1);
    verify(() => catalogRepository.fetchTrackProgress(_trackId)).called(2);
    expect(errorReporter.reportedErrors, isEmpty);
  });

  test('report failing with BadRequestException is reported and not invalidated',
      () async {
    final _MockLessonPositionRepository positionRepository =
        _MockLessonPositionRepository();
    when(() => positionRepository.reportReached(any(), any())).thenAnswer(
      (_) async => throw const BadRequestException('Block x not in y'),
    );
    final _RecordingErrorReporter errorReporter = _RecordingErrorReporter();

    final ProviderContainer container = _container(
      positionRepository: positionRepository,
      catalogRepository: catalogRepository,
      errorReporter: errorReporter,
    );

    container.listen(
      trackProgressProvider(_trackId),
      (AsyncValue<TrackProgress>? previous, AsyncValue<TrackProgress> next) {},
    );
    await container.read(trackProgressProvider(_trackId).future);

    await container
        .read(lessonPositionControllerProvider(_lessonId).notifier)
        .report(_blockId);

    await container.read(trackProgressProvider(_trackId).future);

    expect(errorReporter.reportedErrors.length, 1);
    expect(errorReporter.reportedErrors.single, isA<BadRequestException>());
    verify(() => catalogRepository.fetchTrackProgress(_trackId)).called(1);
  });

  test('report failing with a network error is swallowed and not invalidated',
      () async {
    final _MockLessonPositionRepository positionRepository =
        _MockLessonPositionRepository();
    when(() => positionRepository.reportReached(any(), any()))
        .thenAnswer((_) async => throw const NetworkException());
    final _RecordingErrorReporter errorReporter = _RecordingErrorReporter();

    final ProviderContainer container = _container(
      positionRepository: positionRepository,
      catalogRepository: catalogRepository,
      errorReporter: errorReporter,
    );

    container.listen(
      trackProgressProvider(_trackId),
      (AsyncValue<TrackProgress>? previous, AsyncValue<TrackProgress> next) {},
    );
    await container.read(trackProgressProvider(_trackId).future);

    await container
        .read(lessonPositionControllerProvider(_lessonId).notifier)
        .report(_blockId);

    await container.read(trackProgressProvider(_trackId).future);

    expect(errorReporter.reportedErrors, isEmpty);
    verify(() => catalogRepository.fetchTrackProgress(_trackId)).called(1);
  });

  test('flushOnExit refreshes homeOverview after the position write', () async {
    final _MockLessonPositionRepository positionRepository =
        _MockLessonPositionRepository();
    when(() => positionRepository.reportReached(any(), any()))
        .thenAnswer((_) async {});
    final _RecordingErrorReporter errorReporter = _RecordingErrorReporter();

    final ProviderContainer container = _container(
      positionRepository: positionRepository,
      catalogRepository: catalogRepository,
      errorReporter: errorReporter,
    );

    container.listen(
      homeOverviewProvider,
      (AsyncValue<HomeOverview>? previous, AsyncValue<HomeOverview> next) {},
    );
    await container.read(homeOverviewProvider.future);

    final LessonPositionController controller =
        container.read(lessonPositionControllerProvider(_lessonId).notifier);
    await controller.report(_blockId);
    await controller.flushOnExit();
    await container.read(homeOverviewProvider.future);

    verify(() => catalogRepository.fetchHomeOverview()).called(2);
  });

  test('report alone does not refetch homeOverview (no per-advance hot path)',
      () async {
    final _MockLessonPositionRepository positionRepository =
        _MockLessonPositionRepository();
    when(() => positionRepository.reportReached(any(), any()))
        .thenAnswer((_) async {});
    final _RecordingErrorReporter errorReporter = _RecordingErrorReporter();

    final ProviderContainer container = _container(
      positionRepository: positionRepository,
      catalogRepository: catalogRepository,
      errorReporter: errorReporter,
    );

    container.listen(
      homeOverviewProvider,
      (AsyncValue<HomeOverview>? previous, AsyncValue<HomeOverview> next) {},
    );
    await container.read(homeOverviewProvider.future);

    await container
        .read(lessonPositionControllerProvider(_lessonId).notifier)
        .report(_blockId);
    await container.read(homeOverviewProvider.future);

    verify(() => catalogRepository.fetchHomeOverview()).called(1);
  });

  test(
      'flushOnExit invalidates homeOverview only AFTER the in-flight write '
      'completes', () async {
    final _MockLessonPositionRepository positionRepository =
        _MockLessonPositionRepository();
    final Completer<void> write = Completer<void>();
    when(() => positionRepository.reportReached(any(), any()))
        .thenAnswer((_) => write.future);
    final _RecordingErrorReporter errorReporter = _RecordingErrorReporter();

    int homeCalls = 0;
    when(() => catalogRepository.fetchHomeOverview()).thenAnswer((_) async {
      homeCalls++;
      return const HomeOverview(subjects: []);
    });

    final ProviderContainer container = _container(
      positionRepository: positionRepository,
      catalogRepository: catalogRepository,
      errorReporter: errorReporter,
    );

    container.listen(
      homeOverviewProvider,
      (AsyncValue<HomeOverview>? previous, AsyncValue<HomeOverview> next) {},
    );
    await container.read(homeOverviewProvider.future);
    expect(homeCalls, 1);

    final LessonPositionController controller =
        container.read(lessonPositionControllerProvider(_lessonId).notifier);
    unawaited(controller.report(_blockId));
    final Future<void> flush = controller.flushOnExit();

    await Future<void>.delayed(Duration.zero);
    expect(homeCalls, 1,
        reason: 'home must not refetch while the position write is in flight');

    write.complete();
    await flush;
    await container.read(homeOverviewProvider.future);
    expect(homeCalls, 2, reason: 'home refetches once the write has landed');
  });
}
