import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/catalog/domain/track.dart';
import 'package:mate/features/catalog/domain/track_overview.dart';
import 'package:mate/features/catalog/presentation/catalog_providers.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mate/features/catalog/presentation/tracks_screen.dart';

const String _subjectId = 's1';

Widget _pump(List<Override> overrides) {
  return ProviderScope(
    overrides: <Override>[
      subjectByIdProvider(_subjectId).overrideWith(
        (Ref ref) async =>
            const Subject(id: _subjectId, name: 'Química'),
      ),
      ...overrides,
    ],
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const TracksScreen(subjectId: _subjectId),
    ),
  );
}

void main() {
  testWidgets('shows loading while tracks resolve',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        tracksOverviewProvider(_subjectId).overrideWith(
          (Ref ref) => Completer<List<TrackOverview>>().future,
        ),
      ]),
    );

    expect(find.byKey(const Key('loading')), findsOneWidget);
  });

  testWidgets('renders started and not-started track cards',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        tracksOverviewProvider(_subjectId).overrideWith(
          (Ref ref) async => const <TrackOverview>[
            TrackOverview(
              track:
                  Track(id: 't1', title: 'Química — base', description: 'base'),
              completedLessons: 3,
              totalLessons: 8,
            ),
            TrackOverview(
              track: Track(id: 't2', title: 'Química — ENEM'),
              completedLessons: 0,
              totalLessons: 12,
            ),
          ],
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('track-card-t1')), findsOneWidget);
    expect(find.byKey(const Key('track-card-t2')), findsOneWidget);
    expect(find.text('Química — base'), findsOneWidget);
    expect(find.text('TRILHA · 8 AULAS'), findsOneWidget);
    expect(find.text('3/8'), findsOneWidget);
    expect(find.text('Continuar'), findsOneWidget);
    expect(find.text('EM ANDAMENTO'), findsOneWidget);
    expect(find.text('Começar'), findsOneWidget);
    expect(find.text('NÃO INICIADA'), findsOneWidget);
  });

  testWidgets('shows the empty state when there are no tracks',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        tracksOverviewProvider(_subjectId)
            .overrideWith((Ref ref) async => const <TrackOverview>[]),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('tracks-empty')), findsOneWidget);
  });

  testWidgets('shows error + retry on failure', (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        tracksOverviewProvider(_subjectId).overrideWith(
          (Ref ref) async => throw const NetworkException(),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('error-retry')), findsOneWidget);
  });
}
