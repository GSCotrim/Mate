import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/data/catalog_repository.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/catalog/domain/track.dart';
import 'package:mate/features/catalog/domain/track_overview.dart';
import 'package:mate/features/catalog/domain/track_progress.dart';
import 'package:mate/features/catalog/presentation/catalog_providers.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mate/features/catalog/presentation/tracks_screen.dart';
import 'package:mocktail/mocktail.dart';

class _MockCatalogRepository extends Mock implements CatalogRepository {}

const String _subjectId = 's1';

const List<Track> _tracks = <Track>[
  Track(id: 't1', title: 'Química — base', description: 'base'),
];

const TrackProgress _progress = TrackProgress(
  completedLessons: 3,
  totalLessons: 8,
  lessonPercents: <String, int>{},
);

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

  testWidgets('retry recovers when the tracks fetch fails then succeeds',
      (WidgetTester tester) async {
    final _MockCatalogRepository repository = _MockCatalogRepository();
    int fetchTracksCalls = 0;
    when(() => repository.fetchTracks(any())).thenAnswer((_) async {
      fetchTracksCalls++;
      if (fetchTracksCalls == 1) {
        throw const NetworkException();
      }
      return _tracks;
    });
    when(() => repository.fetchTrackProgress(any()))
        .thenAnswer((_) async => _progress);

    await tester.pumpWidget(
      _pump(<Override>[
        catalogRepositoryProvider.overrideWithValue(repository),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('error-retry')), findsOneWidget);
    expect(find.byKey(const Key('tracks-list')), findsNothing);

    await tester.tap(find.byKey(const Key('error-retry-button')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('tracks-list')), findsOneWidget);
    expect(find.byKey(const Key('error-retry')), findsNothing);
  });

  testWidgets('retry recovers when the progress fetch fails then succeeds',
      (WidgetTester tester) async {
    final _MockCatalogRepository repository = _MockCatalogRepository();
    when(() => repository.fetchTracks(any()))
        .thenAnswer((_) async => _tracks);
    int fetchTrackProgressCalls = 0;
    when(() => repository.fetchTrackProgress(any())).thenAnswer((_) async {
      fetchTrackProgressCalls++;
      if (fetchTrackProgressCalls == 1) {
        throw const NetworkException();
      }
      return _progress;
    });

    await tester.pumpWidget(
      _pump(<Override>[
        catalogRepositoryProvider.overrideWithValue(repository),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('error-retry')), findsOneWidget);
    expect(find.byKey(const Key('tracks-list')), findsNothing);

    await tester.tap(find.byKey(const Key('error-retry-button')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('tracks-list')), findsOneWidget);
    expect(find.byKey(const Key('error-retry')), findsNothing);
  });
}
