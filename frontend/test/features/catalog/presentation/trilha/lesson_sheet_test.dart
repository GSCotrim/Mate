import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/domain/lesson_summary.dart';
import 'package:mate/features/catalog/presentation/trilha/lesson_sheet.dart';
import 'package:mate/features/catalog/presentation/trilha/trilha_node_state.dart';
import 'package:mate/shared/widgets/mate_badge.dart';

const LessonSummary _currentLesson = LessonSummary(
  id: 'l4',
  title: 'Ligações químicas',
  description: 'Como os átomos se unem.',
  exerciseCount: 5,
  estimatedMinutes: 8,
);

const LessonSummary _notStartedLesson = LessonSummary(
  id: 'l1',
  title: 'Fundamentos da Química',
  description: 'Introdução.',
  estimatedMinutes: 6,
);

const LessonSummary _lockedLesson = LessonSummary(
  id: 'l5',
  title: 'Funções inorgânicas',
);

Widget _app({
  required LessonSummary lesson,
  required TrilhaNodeState state,
  required List<String> pushed,
  int percent = 0,
}) {
  final GoRouter router = GoRouter(
    initialLocation: '/',
    routes: <RouteBase>[
      GoRoute(
        path: '/',
        builder: (BuildContext context, GoRouterState s) => Scaffold(
          body: Center(
            child: ElevatedButton(
              key: const Key('open-sheet'),
              onPressed: () => showLessonSheet(
                context,
                lesson: lesson,
                state: state,
                aulaNumber: 4,
                percent: percent,
              ),
              child: const Text('open'),
            ),
          ),
        ),
      ),
      GoRoute(
        path: '/lessons/:id',
        builder: (BuildContext context, GoRouterState s) {
          pushed.add(s.pathParameters['id']!);
          return const Scaffold(body: Text('lesson', key: Key('lesson-stub')));
        },
      ),
    ],
  );
  return MaterialApp.router(theme: buildMateTheme(), routerConfig: router);
}

Future<void> _openSheet(WidgetTester tester) async {
  await tester.tap(find.byKey(const Key('open-sheet')));
  await tester.pumpAndSettle();
}

void main() {
  testWidgets('shows title, eyebrow, badge, description and metrics',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _currentLesson,
        state: TrilhaNodeState.current,
        pushed: <String>[],
      ),
    );
    await _openSheet(tester);

    expect(find.text('AULA 4'), findsOneWidget);
    expect(find.text('Ligações químicas'), findsOneWidget);
    expect(find.text('NÃO INICIADA'), findsOneWidget);
    expect(find.text('Como os átomos se unem.'), findsOneWidget);
    expect(find.text('5 exercícios'), findsOneWidget);
    expect(find.text('~8 min'), findsOneWidget);
    expect(find.text('Começar aula'), findsOneWidget);
  });

  testWidgets('hides the exercises metric when the lesson has zero exercises',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _notStartedLesson,
        state: TrilhaNodeState.current,
        pushed: <String>[],
      ),
    );
    await _openSheet(tester);

    expect(find.textContaining('exercícios'), findsNothing);
    expect(find.text('~6 min'), findsOneWidget);
  });

  testWidgets('continue button navigates to the lesson and closes the sheet',
      (WidgetTester tester) async {
    final List<String> pushed = <String>[];
    await tester.pumpWidget(
      _app(
        lesson: _currentLesson,
        state: TrilhaNodeState.current,
        pushed: pushed,
      ),
    );
    await _openSheet(tester);

    await tester.tap(find.byKey(const Key('sheet-continue')));
    await tester.pumpAndSettle();

    expect(pushed, <String>['l4']);
    expect(find.byKey(const Key('lesson-stub')), findsOneWidget);
  });

  testWidgets(
      'current lesson with progress shows "Continuar aula" on the action button',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _currentLesson,
        state: TrilhaNodeState.current,
        pushed: <String>[],
        percent: 45,
      ),
    );
    await _openSheet(tester);

    expect(find.text('Continuar aula'), findsOneWidget);
    expect(find.text('Começar aula'), findsNothing);
  });

  testWidgets(
      'current lesson at zero percent shows "Começar aula" on the action button',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _currentLesson,
        state: TrilhaNodeState.current,
        pushed: <String>[],
        percent: 0,
      ),
    );
    await _openSheet(tester);

    expect(find.text('Começar aula'), findsOneWidget);
    expect(find.text('Continuar aula'), findsNothing);
  });

  testWidgets('done lesson shows "Revisar aula" on the action button',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _currentLesson,
        state: TrilhaNodeState.done,
        pushed: <String>[],
        percent: 45,
      ),
    );
    await _openSheet(tester);

    expect(find.text('Revisar aula'), findsOneWidget);
  });

  testWidgets('locked lesson shows "Bloqueada" on the action button',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _lockedLesson,
        state: TrilhaNodeState.locked,
        pushed: <String>[],
      ),
    );
    await _openSheet(tester);

    expect(
      find.descendant(
        of: find.byKey(const Key('sheet-continue')),
        matching: find.text('Bloqueada'),
      ),
      findsOneWidget,
    );
  });

  testWidgets(
      'current but not-started lesson shows "Não iniciada" and "Começar aula"',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _notStartedLesson,
        state: TrilhaNodeState.current,
        pushed: <String>[],
      ),
    );
    await _openSheet(tester);

    expect(find.text('NÃO INICIADA'), findsOneWidget);
    expect(find.text('EM ANDAMENTO'), findsNothing);
    expect(find.text('Começar aula'), findsOneWidget);
    expect(find.text('Introdução.'), findsOneWidget);
  });

  testWidgets('current lesson with progress shows the percent badge',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _currentLesson,
        state: TrilhaNodeState.current,
        pushed: <String>[],
        percent: 45,
      ),
    );
    await _openSheet(tester);

    expect(find.text('EM ANDAMENTO · 45%'), findsOneWidget);
    final MateBadge badge = tester.widget<MateBadge>(find.byType(MateBadge));
    expect(badge.state, MateBadgeState.prog);
    expect(badge.label, 'Em andamento · 45%');
  });

  testWidgets('current lesson with a single-digit percent is not padded',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _currentLesson,
        state: TrilhaNodeState.current,
        pushed: <String>[],
        percent: 5,
      ),
    );
    await _openSheet(tester);

    expect(find.text('EM ANDAMENTO · 5%'), findsOneWidget);
  });

  testWidgets('current lesson at zero percent keeps the not-started badge',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _currentLesson,
        state: TrilhaNodeState.current,
        pushed: <String>[],
        percent: 0,
      ),
    );
    await _openSheet(tester);

    final MateBadge badge = tester.widget<MateBadge>(find.byType(MateBadge));
    expect(badge.state, MateBadgeState.lock);
    expect(badge.label, 'Não iniciada');
  });

  testWidgets('done lesson keeps the completed badge even with a percent',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _currentLesson,
        state: TrilhaNodeState.done,
        pushed: <String>[],
        percent: 45,
      ),
    );
    await _openSheet(tester);

    final MateBadge badge = tester.widget<MateBadge>(find.byType(MateBadge));
    expect(badge.state, MateBadgeState.done);
    expect(badge.label, 'Concluída');
  });

  testWidgets('locked lesson keeps the locked badge even with a percent',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _lockedLesson,
        state: TrilhaNodeState.locked,
        pushed: <String>[],
        percent: 45,
      ),
    );
    await _openSheet(tester);

    final MateBadge badge = tester.widget<MateBadge>(find.byType(MateBadge));
    expect(badge.state, MateBadgeState.lock);
    expect(badge.label, 'Bloqueada');
  });

  testWidgets('locked lesson shows a disabled action and hides metrics',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _app(
        lesson: _lockedLesson,
        state: TrilhaNodeState.locked,
        pushed: <String>[],
      ),
    );
    await _openSheet(tester);

    expect(find.text('BLOQUEADA'), findsOneWidget);
    expect(find.text('exercícios'), findsNothing);
    expect(find.textContaining('min'), findsNothing);

    final FilledButton button = tester.widget<FilledButton>(
      find.byKey(const Key('sheet-continue')),
    );
    expect(button.onPressed, isNull);
  });
}
