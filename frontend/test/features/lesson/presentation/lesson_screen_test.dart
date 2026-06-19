import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/domain/home_overview.dart';
import 'package:mate/features/catalog/domain/subject_overview.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mate/features/lesson/data/lesson_repository.dart';
import 'package:mate/features/lesson/domain/answer_result.dart';
import 'package:mate/features/lesson/domain/exercise.dart';
import 'package:mate/features/lesson/domain/exercise_option.dart';
import 'package:mate/features/lesson/domain/full_lesson.dart';
import 'package:mate/features/lesson/domain/lesson_block.dart';
import 'package:mate/features/lesson/presentation/lesson_providers.dart';
import 'package:mate/features/lesson/presentation/lesson_screen.dart';
import 'package:mate/features/lesson/presentation/widgets/mc_exercise.dart';
import 'package:mate/features/lesson/presentation/widgets/written_exercise.dart';
import 'package:mate/features/progress/domain/streak.dart';
import 'package:mate/features/progress/presentation/streak_providers.dart';
import 'package:mocktail/mocktail.dart';

class _MockLessonRepository extends Mock implements LessonRepository {}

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

Widget _pump(_MockLessonRepository repository, FullLesson lesson) {
  return ProviderScope(
    overrides: <Override>[
      lessonRepositoryProvider.overrideWithValue(repository),
      lessonProvider(_lessonId).overrideWith((Ref ref) async => lesson),
    ],
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const LessonScreen(lessonId: _lessonId),
    ),
  );
}

void main() {
  late _MockLessonRepository repository;

  setUp(() {
    repository = _MockLessonRepository();
  });

  testWidgets('renders the first block as a card with a progress indicator',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(
        repository,
        _lessonWith(const <LessonBlock>[
          ContentBlock(contentMarkdown: 'Introdução às ligações.'),
          ExerciseBlock(exercise: _mcExercise),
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
          ContentBlock(contentMarkdown: 'Introdução às ligações.'),
          ExerciseBlock(exercise: _mcExercise),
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
          ExerciseBlock(exercise: _mcExercise),
          ContentBlock(contentMarkdown: 'Resumo final.'),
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
          ContentBlock(contentMarkdown: 'Primeira.'),
          ContentBlock(contentMarkdown: 'Segunda.'),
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
          const <LessonBlock>[ExerciseBlock(exercise: _writtenExercise)],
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
          const <LessonBlock>[ExerciseBlock(exercise: markdownExercise)],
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
            ContentBlock(contentMarkdown: 'Conteúdo da aula.'),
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

    await tester.pumpWidget(
      _pump(
        repository,
        _lessonWith(const <LessonBlock>[
          ContentBlock(contentMarkdown: 'Resumo.'),
        ]),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Concluir aula'), findsOneWidget);
    await tester.tap(find.byKey(const Key('lesson-continue')));
    await tester.pumpAndSettle();

    verify(() => repository.completeLesson(_lessonId)).called(1);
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
        _lessonWith(const <LessonBlock>[ExerciseBlock(exercise: _mcExercise)]),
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
        ContentBlock(contentMarkdown: 'Introdução às ligações.'),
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
            ContentBlock(contentMarkdown: 'Conteúdo.'),
          ]),
        ),
        streakProvider.overrideWith((Ref ref) async =>
            Streak(currentStreak: 3, longestStreak: 5)),
        homeOverviewProvider.overrideWith((Ref ref) async =>
            const HomeOverview(subjects: <SubjectOverview>[])),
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
}
