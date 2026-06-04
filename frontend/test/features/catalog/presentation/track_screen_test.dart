import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/domain/lesson_summary.dart';
import 'package:mate/features/catalog/domain/track_detail.dart';
import 'package:mate/features/catalog/domain/track_progress.dart';
import 'package:mate/features/catalog/presentation/catalog_providers.dart';
import 'package:mate/features/catalog/presentation/track_screen.dart';

const String _trackId = 't1';

const TrackDetail _detail = TrackDetail(
  id: _trackId,
  title: 'Química — base',
  lessons: <LessonSummary>[
    LessonSummary(id: 'l1', title: 'Aula 1'),
    LessonSummary(id: 'l2', title: 'Aula 2'),
    LessonSummary(id: 'l3', title: 'Aula 3'),
  ],
);

Widget _pump(List<Override> overrides) {
  return ProviderScope(
    overrides: overrides,
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const TrackScreen(trackId: _trackId),
    ),
  );
}

void main() {
  testWidgets('shows loading while the track detail resolves',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        trackDetailProvider(_trackId).overrideWith(
          (Ref ref) => Completer<TrackDetail>().future,
        ),
      ]),
    );

    expect(find.byKey(const Key('loading')), findsOneWidget);
  });

  testWidgets('renders progress header and lesson nodes with states',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        trackDetailProvider(_trackId).overrideWith((Ref ref) async => _detail),
        trackProgressProvider(_trackId).overrideWith(
          (Ref ref) async =>
              const TrackProgress(completedLessons: 1, totalLessons: 3),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('track-trilha')), findsOneWidget);
    expect(find.text('1 de 3 aulas concluídas'), findsOneWidget);
    expect(find.byKey(const Key('lesson-node-l1')), findsOneWidget);
    expect(find.byKey(const Key('lesson-node-l2')), findsOneWidget);
    expect(find.byKey(const Key('lesson-node-l3')), findsOneWidget);
    expect(find.text('CONCLUÍDA'), findsOneWidget);
    expect(find.text('COMEÇAR'), findsOneWidget);
  });

  testWidgets('shows the empty state when the track has no lessons',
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

  testWidgets('shows error + retry on failure', (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        trackDetailProvider(_trackId).overrideWith(
          (Ref ref) async => throw const NetworkException(),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('error-retry')), findsOneWidget);
  });
}
