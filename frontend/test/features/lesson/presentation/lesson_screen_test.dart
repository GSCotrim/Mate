import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/observability/error_reporter.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/data/catalog_repository.dart';
import 'package:mate/features/catalog/domain/home_overview.dart';
import 'package:mate/features/catalog/domain/subject_overview.dart';
import 'package:mate/features/catalog/domain/track_progress.dart';
import 'package:mate/features/catalog/presentation/catalog_providers.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mate/features/lesson/data/lesson_position_repository.dart';
import 'package:mate/features/lesson/data/lesson_repository.dart';
import 'package:mate/features/lesson/domain/answer_result.dart';
import 'package:mate/features/lesson/domain/exercise.dart';
import 'package:mate/features/lesson/domain/exercise_option.dart';
import 'package:mate/features/lesson/domain/full_lesson.dart';
import 'package:mate/features/lesson/domain/lesson_block.dart';
import 'package:mate/features/lesson/domain/lesson_position.dart';
import 'package:mate/features/lesson/domain/unsupported_block_cause.dart';
import 'package:mate/features/lesson/presentation/lesson_providers.dart';
import 'package:mate/features/lesson/presentation/interactive/function_plot.dart';
import 'package:mate/features/lesson/presentation/lesson_screen.dart';
import 'package:mate/features/lesson/presentation/widgets/interactive_card.dart';
import 'package:mate/features/lesson/presentation/widgets/mc_exercise.dart';
import 'package:mate/features/lesson/presentation/widgets/written_exercise.dart';
import 'package:mate/features/progress/domain/streak.dart';
import 'package:mate/features/progress/presentation/streak_providers.dart';
import 'package:mocktail/mocktail.dart';

import '../interactive_samples.dart';

class _MockLessonRepository extends Mock implements LessonRepository {}

class _MockCatalogRepository extends Mock implements CatalogRepository {}

class _MockLessonPositionRepository extends Mock
    implements LessonPositionRepository {}

class _RecordingErrorReporter implements ErrorReporter {
  final List<Object> reportedErrors = <Object>[];

  @override
  void report(Object error, StackTrace stackTrace) {
    reportedErrors.add(error);
  }
}

LessonPositionRepository _stubbedPositionRepo() {
  final _MockLessonPositionRepository repo = _MockLessonPositionRepository();
  when(() => repo.reportReached(any(), any())).thenAnswer((_) async {});
  return repo;
}

const String _lessonId = 'l1';

const Exercise _mcExercise = Exercise(
  id: 'e1',
  type: ExerciseType.multipleChoice,
  prompt: 'Qual é a ligação?',
  options: <ExerciseOption>[
    ExerciseOption(id: 'o1', text: 'Iônica'),
    ExerciseOption(id: 'o2', text: 'Covalente'),
  ],
);

const Exercise _writtenExercise = Exercise(
  id: 'e2',
  type: ExerciseType.written,
  prompt: 'Explique a ligação covalente.',
);

FullLesson _lessonWith(List<LessonBlock> blocks) => FullLesson(
      id: _lessonId,
      title: 'Ligações químicas',
      blocks: blocks,
    );

FullLesson _lessonWithBlocks() => _lessonWith(
      const <LessonBlock>[
        ContentBlock(id: 'blk-0', contentMarkdown: 'Bloco zero'),
        ContentBlock(id: 'blk-1', contentMarkdown: 'Bloco um'),
        ContentBlock(id: 'blk-2', contentMarkdown: 'Bloco dois'),
        ContentBlock(id: 'blk-3', contentMarkdown: 'Bloco três'),
      ],
    );

Widget _pump(_MockLessonRepository repository, FullLesson lesson) {
  return ProviderScope(
    overrides: <Override>[
      lessonRepositoryProvider.overrideWithValue(repository),
      lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
      lessonPositionProvider(_lessonId)
          .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
      lessonPositionRepositoryProvider.overrideWithValue(_stubbedPositionRepo()),
    ],
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const LessonScreen(lessonId: _lessonId),
    ),
  );
}

Widget _pumpWith(
  _MockLessonRepository repository,
  FullLesson lesson, {
  LessonPositionRepository? positionRepo,
  ErrorReporter? errorReporter,
}) {
  return ProviderScope(
    overrides: <Override>[
      lessonRepositoryProvider.overrideWithValue(repository),
      lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
      lessonPositionProvider(_lessonId)
          .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
      lessonPositionRepositoryProvider
          .overrideWithValue(positionRepo ?? _stubbedPositionRepo()),
      if (errorReporter != null)
        errorReporterProvider.overrideWithValue(errorReporter),
    ],
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const LessonScreen(lessonId: _lessonId),
    ),
  );
}

void main() {
  late _MockLessonRepository repository;

  setUpAll(() => registerFallbackValue(''));

  setUp(() {
    repository = _MockLessonRepository();
  });

  testWidgets('resumes at the furthest reached block',
      (WidgetTester tester) async {
    final FullLesson lesson = _lessonWithBlocks();
    final LessonPositionRepository positionRepo = _stubbedPositionRepo();
    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
          lessonPositionProvider(_lessonId).overrideWith(
            (Ref ref) async => const LessonPosition(
              resumeBlockId: 'blk-2',
              blocksReached: 3,
              totalBlocks: 4,
              percent: 75,
            ),
          ),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('3/4'), findsOneWidget);
    expect(find.text('Bloco dois'), findsOneWidget);
    expect(find.text('Bloco zero'), findsNothing);
    verifyNever(() => positionRepo.reportReached(any(), any()));
  });

  testWidgets('reports the reached block on advance',
      (WidgetTester tester) async {
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});

    final FullLesson lesson = _lessonWithBlocks();
    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionProvider(_lessonId)
              .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    verify(() => positionRepo.reportReached(_lessonId, 'blk-1')).called(1);
    verifyNever(() => positionRepo.reportReached(any(), 'blk-0'));
    verifyNoMoreInteractions(positionRepo);
  });

  testWidgets('reports the reached block on placeholder advance',
      (WidgetTester tester) async {
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});

    final FullLesson lesson = _lessonWith(const <LessonBlock>[
      ExercisePlaceholderBlock(id: 'blk-0'),
      ContentBlock(id: 'blk-1', contentMarkdown: 'Bloco um'),
    ]);
    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionProvider(_lessonId)
              .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-placeholder-continue')));
    await tester.pumpAndSettle();

    verify(() => positionRepo.reportReached(_lessonId, 'blk-1')).called(1);
    verifyNever(() => positionRepo.reportReached(any(), 'blk-0'));
  });

  testWidgets('reports the reached block on exercise advance',
      (WidgetTester tester) async {
    when(() => repository.submitAnswer('e1', optionId: 'o2')).thenAnswer(
      (_) async => const AnswerResult(
        correct: true,
        explanation: 'Compartilham elétrons.',
      ),
    );
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});

    final FullLesson lesson = _lessonWith(const <LessonBlock>[
      ExerciseBlock(id: 'blk-0', exercise: _mcExercise),
      ContentBlock(id: 'blk-1', contentMarkdown: 'Bloco um'),
    ]);
    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionProvider(_lessonId)
              .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('mc-option-o2')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('verdict-submit')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('verdict-continue')));
    await tester.pumpAndSettle();

    verify(() => positionRepo.reportReached(_lessonId, 'blk-1')).called(1);
    verifyNever(() => positionRepo.reportReached(any(), 'blk-0'));
  });

  testWidgets('resumes at block 0 when the stored block is gone',
      (WidgetTester tester) async {
    final FullLesson lesson = _lessonWithBlocks();
    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionProvider(_lessonId).overrideWith(
            (Ref ref) async => const LessonPosition(
              resumeBlockId: 'blk-deleted',
              blocksReached: 2,
              totalBlocks: 4,
              percent: 50,
            ),
          ),
          lessonPositionRepositoryProvider
              .overrideWithValue(_stubbedPositionRepo()),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('1/4'), findsOneWidget);
    expect(find.text('Bloco zero'), findsOneWidget);
  });

  testWidgets('renders the first block as a card with a progress indicator',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(
        repository,
        _lessonWith(const <LessonBlock>[
          ContentBlock(id: 'blk-0', contentMarkdown: 'Introdução às ligações.'),
          ExerciseBlock(id: 'blk-1', exercise: _mcExercise),
        ]),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('lesson-progress')), findsOneWidget);
    expect(find.byKey(const Key('lesson-step-counter')), findsOneWidget);
    expect(find.text('1/2'), findsOneWidget);

    expect(find.text('Introdução às ligações.'), findsOneWidget);
    expect(find.byKey(const Key('lesson-continue')), findsOneWidget);

    expect(find.text('Qual é a ligação?'), findsNothing);
  });

  testWidgets('content card "Continuar" advances to the next card',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(
        repository,
        _lessonWith(const <LessonBlock>[
          ContentBlock(id: 'blk-0', contentMarkdown: 'Introdução às ligações.'),
          ExerciseBlock(id: 'blk-1', exercise: _mcExercise),
        ]),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    expect(find.text('2/2'), findsOneWidget);
    expect(find.byType(McExercise), findsOneWidget);
    expect(find.text('Qual é a ligação?'), findsOneWidget);
  });

  testWidgets(
      'exercise card: cannot advance unanswered; wrong shows retry; '
      'correct shows explanation + Continuar that advances',
      (WidgetTester tester) async {
    when(() => repository.submitAnswer('e1', optionId: 'o1')).thenAnswer(
      (_) async => const AnswerResult(
        correct: false,
        feedback: 'Reveja a eletronegatividade.',
      ),
    );
    when(() => repository.submitAnswer('e1', optionId: 'o2')).thenAnswer(
      (_) async => const AnswerResult(
        correct: true,
        explanation: 'Compartilham elétrons.',
      ),
    );

    await tester.pumpWidget(
      _pump(
        repository,
        _lessonWith(const <LessonBlock>[
          ExerciseBlock(id: 'blk-0', exercise: _mcExercise),
          ContentBlock(id: 'blk-1', contentMarkdown: 'Resumo final.'),
        ]),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('1/2'), findsOneWidget);
    expect(find.byKey(const Key('verdict-continue')), findsNothing);
    expect(find.byKey(const Key('lesson-continue')), findsNothing);

    await tester.tap(find.byKey(const Key('mc-option-o1')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('verdict-submit')));
    await tester.pumpAndSettle();

    expect(find.text('Não foi dessa vez.'), findsOneWidget);
    expect(find.text('Reveja a eletronegatividade.'), findsOneWidget);
    expect(find.byKey(const Key('verdict-retry')), findsOneWidget);
    expect(find.text('1/2'), findsOneWidget);

    await tester.tap(find.byKey(const Key('verdict-retry')));
    await tester.pumpAndSettle();
    expect(find.byKey(const Key('verdict-submit')), findsOneWidget);
    expect(find.text('Não foi dessa vez.'), findsNothing);

    await tester.tap(find.byKey(const Key('mc-option-o2')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('verdict-submit')));
    await tester.pumpAndSettle();

    expect(find.text('Boa! Resposta certa.'), findsOneWidget);
    expect(find.text('Compartilham elétrons.'), findsOneWidget);
    expect(find.byKey(const Key('verdict-continue')), findsOneWidget);

    await tester.tap(find.byKey(const Key('verdict-continue')));
    await tester.pumpAndSettle();

    expect(find.text('2/2'), findsOneWidget);
    expect(find.text('Resumo final.'), findsOneWidget);
  });

  testWidgets('can navigate back to a previous card',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(
        repository,
        _lessonWith(const <LessonBlock>[
          ContentBlock(id: 'blk-0', contentMarkdown: 'Primeira.'),
          ContentBlock(id: 'blk-1', contentMarkdown: 'Segunda.'),
        ]),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('lesson-back')), findsNothing);

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();
    expect(find.text('2/2'), findsOneWidget);

    await tester.tap(find.byKey(const Key('lesson-back')));
    await tester.pumpAndSettle();
    expect(find.text('1/2'), findsOneWidget);
    expect(find.text('Primeira.'), findsOneWidget);
  });

  testWidgets('written exercise: correct answer shows the verdict',
      (WidgetTester tester) async {
    when(() => repository.submitAnswer('e2', answer: 'compartilhamento'))
        .thenAnswer(
      (_) async => const AnswerResult(
        correct: true,
        explanation: 'Isso mesmo.',
      ),
    );

    await tester.pumpWidget(
      _pump(
        repository,
        _lessonWith(
          const <LessonBlock>[
            ExerciseBlock(id: 'blk-0', exercise: _writtenExercise),
          ],
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byType(WrittenExercise), findsOneWidget);
    await tester.enterText(
      find.byKey(const Key('written-input')),
      'compartilhamento',
    );
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('verdict-submit')));
    await tester.pumpAndSettle();

    expect(find.text('Boa! Resposta certa.'), findsOneWidget);
    expect(find.text('Isso mesmo.'), findsOneWidget);
    verify(() => repository.submitAnswer('e2', answer: 'compartilhamento'))
        .called(1);
  });

  testWidgets(
      'renders markdown (bold) in the prompt and explanation, '
      'not literal asterisks', (WidgetTester tester) async {
    const Exercise markdownExercise = Exercise(
      id: 'e1',
      type: ExerciseType.multipleChoice,
      prompt: 'O número de massa **A** é a soma de:',
      options: <ExerciseOption>[
        ExerciseOption(id: 'o1', text: 'prótons e elétrons'),
        ExerciseOption(id: 'o2', text: 'prótons e nêutrons'),
      ],
    );
    when(() => repository.submitAnswer('e1', optionId: 'o2')).thenAnswer(
      (_) async => const AnswerResult(
        correct: true,
        explanation: 'Isso: **A** = prótons + nêutrons.',
      ),
    );

    await tester.pumpWidget(
      _pump(
        repository,
        _lessonWith(
          const <LessonBlock>[
            ExerciseBlock(id: 'blk-0', exercise: markdownExercise),
          ],
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(
      find.textContaining('**', findRichText: true),
      findsNothing,
      reason: 'prompt bold should render, not show literal asterisks',
    );

    await tester.tap(find.byKey(const Key('mc-option-o2')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('verdict-submit')));
    await tester.pumpAndSettle();

    expect(find.text('Boa! Resposta certa.'), findsOneWidget);
    expect(
      find.textContaining('**', findRichText: true),
      findsNothing,
      reason: 'explanation bold should render, not show literal asterisks',
    );
  });

  testWidgets('a lesson with a summary shows the Resumindo step at the end',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(
        repository,
        const FullLesson(
          id: _lessonId,
          title: 'Ligações químicas',
          summary: <String>['Ponto um do resumo.', 'Ponto dois do resumo.'],
          blocks: <LessonBlock>[
            ContentBlock(id: 'blk-0', contentMarkdown: 'Conteúdo da aula.'),
          ],
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('1/2'), findsOneWidget);
    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    expect(find.text('2/2'), findsOneWidget);
    expect(find.text('Resumindo'), findsOneWidget);
    expect(find.text('ÚLTIMA ETAPA'), findsOneWidget);
    expect(
      find.textContaining('Ponto um do resumo.', findRichText: true),
      findsOneWidget,
    );
    expect(find.byKey(const Key('lesson-finish')), findsOneWidget);
  });

  testWidgets(
      'reaching the end and tapping "Concluir aula" calls completeLesson',
      (WidgetTester tester) async {
    when(() => repository.completeLesson(_lessonId)).thenAnswer((_) async {});
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});

    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith(
            (Ref ref) async => _lessonWith(const <LessonBlock>[
              ContentBlock(id: 'blk-0', contentMarkdown: 'Resumo.'),
            ]),
          ),
          lessonPositionProvider(_lessonId)
              .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Concluir aula'), findsOneWidget);
    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    verify(() => repository.completeLesson(_lessonId)).called(1);
    verifyNever(() => positionRepo.reportReached(any(), any()));
  });

  testWidgets('exercise as last block: correct answer completes the lesson',
      (WidgetTester tester) async {
    when(() => repository.submitAnswer('e1', optionId: 'o2')).thenAnswer(
      (_) async => const AnswerResult(
        correct: true,
        explanation: 'Compartilham elétrons.',
      ),
    );
    when(() => repository.completeLesson(_lessonId)).thenAnswer((_) async {});

    await tester.pumpWidget(
      _pump(
        repository,
        _lessonWith(
          const <LessonBlock>[ExerciseBlock(id: 'blk-0', exercise: _mcExercise)],
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('mc-option-o2')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('verdict-submit')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('verdict-continue')));
    await tester.pumpAndSettle();

    verify(() => repository.completeLesson(_lessonId)).called(1);
  });

  testWidgets('renders lesson tags as chips on the first card',
      (WidgetTester tester) async {
    const FullLesson lesson = FullLesson(
      id: _lessonId,
      title: 'Ligações químicas',
      tags: <String>['Química geral', 'ENEM'],
      blocks: <LessonBlock>[
        ContentBlock(id: 'blk-0', contentMarkdown: 'Introdução às ligações.'),
      ],
    );

    await tester.pumpWidget(_pump(repository, lesson));
    await tester.pumpAndSettle();

    expect(find.text('Química geral'), findsOneWidget);
    expect(find.text('ENEM'), findsOneWidget);
  });

  testWidgets('completing a lesson invalidates streakProvider and homeOverviewProvider',
      (WidgetTester tester) async {
    final List<String> invalidated = <String>[];

    when(() => repository.completeLesson(_lessonId)).thenAnswer((_) async {});

    final ProviderContainer container = ProviderContainer(
      overrides: <Override>[
        lessonRepositoryProvider.overrideWithValue(repository),
        lessonProvider(_lessonId).overrideWith(
          (Ref ref) async => _lessonWith(const <LessonBlock>[
            ContentBlock(id: 'blk-0', contentMarkdown: 'Conteúdo.'),
          ]),
        ),
        streakProvider.overrideWith((Ref ref) async =>
            Streak(currentStreak: 3, longestStreak: 5)),
        homeOverviewProvider.overrideWith((Ref ref) async =>
            const HomeOverview(subjects: <SubjectOverview>[])),
        lessonPositionProvider(_lessonId)
            .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
        lessonPositionRepositoryProvider
            .overrideWithValue(_stubbedPositionRepo()),
      ],
    );
    addTearDown(container.dispose);

    container.listen(
      streakProvider,
      (AsyncValue<Streak?>? prev, AsyncValue<Streak?> next) {
        if (next.isLoading) {
          invalidated.add('streak');
        }
      },
      fireImmediately: false,
    );
    container.listen(
      homeOverviewProvider,
      (AsyncValue<HomeOverview>? prev, AsyncValue<HomeOverview> next) {
        if (next.isLoading) {
          invalidated.add('homeOverview');
        }
      },
      fireImmediately: false,
    );

    await tester.pumpWidget(
      UncontrolledProviderScope(
        container: container,
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    verify(() => repository.completeLesson(_lessonId)).called(1);
    expect(invalidated, contains('streak'),
        reason: 'streakProvider must be invalidated after completion');
    expect(invalidated, contains('homeOverview'),
        reason: 'homeOverviewProvider must be invalidated after completion');
  });

  testWidgets(
      'advancing and the report resolving refetches trackProgressProvider '
      'family-wide', (WidgetTester tester) async {
    final _MockCatalogRepository catalogRepository = _MockCatalogRepository();
    when(() => catalogRepository.fetchTrackProgress(any())).thenAnswer(
      (_) async => const TrackProgress(
        completedLessons: 0,
        totalLessons: 3,
        lessonPercents: <String, int>{},
      ),
    );
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});

    final ProviderContainer container = ProviderContainer(
      overrides: <Override>[
        lessonRepositoryProvider.overrideWithValue(repository),
        lessonProvider(_lessonId).overrideWith(
          (Ref ref) async => _lessonWith(const <LessonBlock>[
            ContentBlock(id: 'blk-0', contentMarkdown: 'Bloco zero'),
            ContentBlock(id: 'blk-1', contentMarkdown: 'Bloco um'),
          ]),
        ),
        lessonPositionProvider(_lessonId)
            .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
        lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
        catalogRepositoryProvider.overrideWithValue(catalogRepository),
      ],
    );
    addTearDown(container.dispose);

    container.listen(
      trackProgressProvider('t1'),
      (AsyncValue<TrackProgress>? previous, AsyncValue<TrackProgress> next) {},
    );
    await container.read(trackProgressProvider('t1').future);

    await tester.pumpWidget(
      UncontrolledProviderScope(
        container: container,
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    await container.read(trackProgressProvider('t1').future);
    verify(() => positionRepo.reportReached(_lessonId, 'blk-1')).called(1);
    verify(() => catalogRepository.fetchTrackProgress('t1')).called(2);

    await tester.pumpWidget(const SizedBox());
    await tester.pumpAndSettle();
  });

  testWidgets(
      'reports the last real block on advance but nothing for the summary page',
      (WidgetTester tester) async {
    when(() => repository.completeLesson(_lessonId)).thenAnswer((_) async {});
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});

    const FullLesson lesson = FullLesson(
      id: _lessonId,
      title: 'Ligações químicas',
      summary: <String>['Ponto um.', 'Ponto dois.'],
      blocks: <LessonBlock>[
        ContentBlock(id: 'blk-0', contentMarkdown: 'Bloco zero'),
        ContentBlock(id: 'blk-1', contentMarkdown: 'Bloco um'),
      ],
    );

    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionProvider(_lessonId)
              .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('1/3'), findsOneWidget);
    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    expect(find.text('2/3'), findsOneWidget);
    expect(find.text('Bloco um'), findsOneWidget);
    verify(() => positionRepo.reportReached(_lessonId, 'blk-1')).called(1);
    verifyNoMoreInteractions(positionRepo);

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    expect(find.text('3/3'), findsOneWidget);
    expect(find.text('Resumindo'), findsOneWidget);
    verifyNever(() => positionRepo.reportReached(any(), any()));
  });

  testWidgets(
      'a failing report is swallowed and the UI still advances',
      (WidgetTester tester) async {
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async => throw Exception('boom'));

    final FullLesson lesson = _lessonWithBlocks();
    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionProvider(_lessonId)
              .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    expect(find.text('2/4'), findsOneWidget);
    expect(find.text('Bloco um'), findsOneWidget);
  });

  testWidgets(
      'a report failing with BadRequestException is reported once and the UI '
      'still advances', (WidgetTester tester) async {
    final _RecordingErrorReporter errorReporter = _RecordingErrorReporter();
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any())).thenAnswer(
      (_) async =>
          throw const BadRequestException('Block x does not belong to y'),
    );

    final FullLesson lesson = _lessonWithBlocks();
    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionProvider(_lessonId)
              .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
          errorReporterProvider.overrideWithValue(errorReporter),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    expect(find.text('2/4'), findsOneWidget);
    expect(find.text('Bloco um'), findsOneWidget);
    expect(errorReporter.reportedErrors.length, 1);
    expect(errorReporter.reportedErrors.single, isA<BadRequestException>());
  });

  testWidgets(
      'a report failing with NetworkException is not reported and the UI '
      'still advances', (WidgetTester tester) async {
    final _RecordingErrorReporter errorReporter = _RecordingErrorReporter();
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async => throw const NetworkException());

    final FullLesson lesson = _lessonWithBlocks();
    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionProvider(_lessonId)
              .overrideWith((Ref ref) async => const LessonPosition.notStarted()),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
          errorReporterProvider.overrideWithValue(errorReporter),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    expect(find.text('2/4'), findsOneWidget);
    expect(find.text('Bloco um'), findsOneWidget);
    expect(errorReporter.reportedErrors, isEmpty);
  });

  testWidgets(
      'a null resumeBlockId with a real payload resumes at block 0',
      (WidgetTester tester) async {
    final FullLesson lesson = _lessonWithBlocks();
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});

    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionProvider(_lessonId).overrideWith(
            (Ref ref) async => const LessonPosition(
              resumeBlockId: null,
              blocksReached: 0,
              totalBlocks: 4,
              percent: 0,
            ),
          ),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('1/4'), findsOneWidget);
    expect(find.text('Bloco zero'), findsOneWidget);
    verifyNever(() => positionRepo.reportReached(any(), any()));
  });

  testWidgets(
      'first advance from a resumed block reports the next block, not the seed',
      (WidgetTester tester) async {
    final FullLesson lesson = _lessonWithBlocks();
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});

    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          lessonRepositoryProvider.overrideWithValue(repository),
          lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
          lessonPositionRepositoryProvider.overrideWithValue(positionRepo),
          lessonPositionProvider(_lessonId).overrideWith(
            (Ref ref) async => const LessonPosition(
              resumeBlockId: 'blk-2',
              blocksReached: 3,
              totalBlocks: 4,
              percent: 75,
            ),
          ),
        ],
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('3/4'), findsOneWidget);
    expect(find.text('Bloco dois'), findsOneWidget);

    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    verify(() => positionRepo.reportReached(_lessonId, 'blk-3')).called(1);
    verifyNever(() => positionRepo.reportReached(any(), 'blk-2'));
  });

  testWidgets(
      'reopening with a lower backend resume does not drag the page back',
      (WidgetTester tester) async {
    final FullLesson lesson = _lessonWithBlocks();
    final ProviderContainer container = ProviderContainer(
      overrides: <Override>[
        lessonRepositoryProvider.overrideWithValue(repository),
        lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
        lessonPositionProvider(_lessonId).overrideWith(
          (Ref ref) async => const LessonPosition(
            resumeBlockId: 'blk-2',
            blocksReached: 3,
            totalBlocks: 4,
            percent: 75,
          ),
        ),
        lessonPositionRepositoryProvider
            .overrideWithValue(_stubbedPositionRepo()),
      ],
    );
    addTearDown(container.dispose);

    container.read(lessonStepControllerProvider(_lessonId).notifier)
      ..unlockAndAdvance()
      ..unlockAndAdvance()
      ..unlockAndAdvance();

    await tester.pumpWidget(
      UncontrolledProviderScope(
        container: container,
        child: MaterialApp(
          theme: buildMateTheme(),
          home: const LessonScreen(lessonId: _lessonId),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('4/4'), findsOneWidget);
    expect(find.text('Bloco três'), findsOneWidget);
    expect(find.text('Bloco dois'), findsNothing);
  });

  testWidgets('unsupported card renders, advances and reports the next block',
      (WidgetTester tester) async {
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});
    final FullLesson lesson = _lessonWith(const <LessonBlock>[
      UnsupportedBlock(
        id: 'blk-0',
        cause: UnsupportedBlockCause.unrecognised,
      ),
      ContentBlock(id: 'blk-1', contentMarkdown: 'Bloco um'),
    ]);
    await tester.pumpWidget(
      _pumpWith(repository, lesson, positionRepo: positionRepo),
    );
    await tester.pumpAndSettle();

    expect(find.text('Atualize o app para ver este conteúdo'), findsOneWidget);
    expect(find.text('Continue para seguir na aula.'), findsOneWidget);
    expect(find.byIcon(Icons.system_update), findsOneWidget);
    expect(find.text('Continuar'), findsOneWidget);

    await tester.tap(find.byKey(const Key('lesson-unsupported-continue')));
    await tester.pumpAndSettle();

    expect(find.text('Bloco um'), findsOneWidget);
    verify(() => positionRepo.reportReached(_lessonId, 'blk-1')).called(1);
  });

  testWidgets('unsupported card as last block completes the lesson',
      (WidgetTester tester) async {
    when(() => repository.completeLesson(_lessonId)).thenAnswer((_) async {});
    await tester.pumpWidget(
      _pumpWith(
        repository,
        _lessonWith(const <LessonBlock>[
          UnsupportedBlock(
            id: 'blk-0',
            cause: UnsupportedBlockCause.unrecognised,
          ),
        ]),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Concluir aula'), findsOneWidget);
    await tester.tap(find.byKey(const Key('lesson-unsupported-continue')));
    await tester.pump();

    verify(() => repository.completeLesson(_lessonId)).called(1);
  });

  testWidgets('interactive card renders the prompt, formula, plot and slider',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pumpWith(
        repository,
        _lessonWith(const <LessonBlock>[
          InteractiveBlock(
            id: 'blk-0',
            prompt: 'Arraste o controle.',
            spec: slopeExplorerSpec,
          ),
          ContentBlock(id: 'blk-1', contentMarkdown: 'Bloco um'),
        ]),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byType(InteractiveCard), findsOneWidget);
    expect(find.text('Arraste o controle.'), findsOneWidget);
    expect(find.text('f(x) = x'), findsOneWidget);
    expect(find.byType(FunctionPlot), findsOneWidget);
    expect(find.byType(Slider), findsOneWidget);
    expect(find.text('Continuar'), findsOneWidget);
  });

  testWidgets('interactive card "Continuar" is not gated and reports the '
      'reached block', (WidgetTester tester) async {
    final _MockLessonPositionRepository positionRepo =
        _MockLessonPositionRepository();
    when(() => positionRepo.reportReached(any(), any()))
        .thenAnswer((_) async {});
    await tester.pumpWidget(
      _pumpWith(
        repository,
        _lessonWith(const <LessonBlock>[
          InteractiveBlock(id: 'blk-0', spec: slopeExplorerSpec),
          ContentBlock(id: 'blk-1', contentMarkdown: 'Bloco um'),
        ]),
        positionRepo: positionRepo,
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-interactive-continue')));
    await tester.pumpAndSettle();

    expect(find.text('Bloco um'), findsOneWidget);
    verify(() => positionRepo.reportReached(_lessonId, 'blk-1')).called(1);
    verifyNever(() => positionRepo.reportReached(any(), 'blk-0'));
  });

  testWidgets('interactive block in last position of a lesson without summary '
      'shows "Concluir aula" and completes the lesson',
      (WidgetTester tester) async {
    when(() => repository.completeLesson(_lessonId)).thenAnswer((_) async {});
    await tester.pumpWidget(
      _pumpWith(
        repository,
        _lessonWith(const <LessonBlock>[
          InteractiveBlock(id: 'blk-0', spec: slopeExplorerSpec),
        ]),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Concluir aula'), findsOneWidget);
    await tester.tap(find.byKey(const Key('lesson-interactive-continue')));
    await tester.pump();

    verify(() => repository.completeLesson(_lessonId)).called(1);
  });

  testWidgets('interactive block followed by a summary advances to the '
      'summary page', (WidgetTester tester) async {
    await tester.pumpWidget(
      _pumpWith(
        repository,
        const FullLesson(
          id: _lessonId,
          title: 'Função afim',
          summary: <String>['Ponto um do resumo.'],
          blocks: <LessonBlock>[
            InteractiveBlock(id: 'blk-0', spec: slopeExplorerSpec),
          ],
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Continuar'), findsOneWidget);
    await tester.tap(find.byKey(const Key('lesson-interactive-continue')));
    await tester.pumpAndSettle();

    expect(find.text('Resumindo'), findsOneWidget);
  });

  testWidgets('opening a lesson reports each malformed spec once and never an '
      'unrecognised block', (WidgetTester tester) async {
    final _RecordingErrorReporter reporter = _RecordingErrorReporter();
    final FullLesson lesson = _lessonWith(const <LessonBlock>[
      UnsupportedBlock(
        id: 'blk-malformed',
        cause: UnsupportedBlockCause.malformedSpec,
      ),
      UnsupportedBlock(
        id: 'blk-unknown',
        cause: UnsupportedBlockCause.unrecognised,
      ),
      ContentBlock(id: 'blk-2', contentMarkdown: 'Bloco dois'),
    ]);
    await tester.pumpWidget(
      _pumpWith(repository, lesson, errorReporter: reporter),
    );
    await tester.pumpAndSettle();

    expect(reporter.reportedErrors, hasLength(1));
    expect(reporter.reportedErrors.single, isA<FormatException>());
    expect(
      (reporter.reportedErrors.single as FormatException).message,
      'Malformed interactive spec in lesson l1, block blk-malformed',
    );

    await tester.tap(find.byKey(const Key('lesson-unsupported-continue')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('lesson-back')));
    await tester.pumpAndSettle();
    await tester.pump();

    expect(find.text('1/3'), findsOneWidget);
    expect(reporter.reportedErrors, hasLength(1));
  });
}
