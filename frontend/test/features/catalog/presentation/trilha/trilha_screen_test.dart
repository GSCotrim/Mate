import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/domain/lesson_summary.dart';
import 'package:mate/features/catalog/domain/track_detail.dart';
import 'package:mate/features/catalog/domain/track_progress.dart';
import 'package:mate/features/catalog/presentation/catalog_providers.dart';
import 'package:mate/features/catalog/presentation/trilha/trilha_node.dart';
import 'package:mate/features/catalog/presentation/trilha/trilha_node_state.dart';
import 'package:mate/features/catalog/presentation/trilha/trilha_screen.dart';

const String _trackId = 't1';

const TrackDetail _detail = TrackDetail(
  id: _trackId,
  title: 'Química — base',
  lessons: <LessonSummary>[
    LessonSummary(
      id: 'l1',
      title: 'Aula 1',
      description: 'Resumo da aula 1.',
      exerciseCount: 7,
      estimatedMinutes: 10,
    ),
    LessonSummary(id: 'l2', title: 'Aula 2'),
    LessonSummary(id: 'l3', title: 'Aula 3'),
  ],
);

Widget _pump(List<Override> overrides) {
  return ProviderScope(
    overrides: overrides,
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const TrilhaScreen(trackId: _trackId),
    ),
  );
}

List<Override> _withProgress(int completed, int total) {
  return <Override>[
    trackDetailProvider(_trackId).overrideWith((Ref ref) async => _detail),
    trackProgressProvider(_trackId).overrideWith(
      (Ref ref) async =>
          TrackProgress(completedLessons: completed, totalLessons: total),
    ),
  ];
}

void main() {
  testWidgets('renders one node per lesson with done/current/locked split',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump(_withProgress(1, 3)));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('track-trilha')), findsOneWidget);
    expect(find.byKey(const Key('lesson-node-l1')), findsOneWidget);
    expect(find.byKey(const Key('lesson-node-l2')), findsOneWidget);
    expect(find.byKey(const Key('lesson-node-l3')), findsOneWidget);
    expect(find.text('1 de 3 aulas concluídas'), findsOneWidget);

    final Iterable<TrilhaNode> nodes =
        tester.widgetList<TrilhaNode>(find.byType(TrilhaNode));
    expect(nodes.length, 3);
    expect(nodes.elementAt(0).state, TrilhaNodeState.done);
    expect(nodes.elementAt(1).state, TrilhaNodeState.current);
    expect(nodes.elementAt(2).state, TrilhaNodeState.locked);
  });

  testWidgets('tapping a node opens the sheet with title, eyebrow and badge',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump(_withProgress(1, 3)));
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-node-l2')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('sheet-continue')), findsOneWidget);
    expect(find.text('AULA 2'), findsOneWidget);
    expect(find.text('Aula 2'), findsWidgets);
    expect(find.text('NÃO INICIADA'), findsOneWidget);
  });

  testWidgets('shows the empty state when there are no lessons',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        trackDetailProvider(_trackId).overrideWith(
          (Ref ref) async => const TrackDetail(
            id: _trackId,
            title: 'Vazia',
            lessons: <LessonSummary>[],
          ),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('track-empty')), findsOneWidget);
  });

  testWidgets(
      'subscribes trackProgressProvider on first build — before detail resolves',
      (WidgetTester tester) async {
    var progressSubscribed = false;
    final Completer<TrackDetail> detailCompleter = Completer<TrackDetail>();

    await tester.pumpWidget(
      _pump(<Override>[
        trackDetailProvider(_trackId).overrideWith(
          (Ref ref) => detailCompleter.future,
        ),
        trackProgressProvider(_trackId).overrideWith((Ref ref) async {
          progressSubscribed = true;
          return const TrackProgress(completedLessons: 1, totalLessons: 3);
        }),
      ]),
    );

    await tester.pump();

    expect(progressSubscribed, isTrue,
        reason: 'trackProgressProvider must be subscribed on the first build, '
            'before trackDetailProvider resolves');
  });
}
