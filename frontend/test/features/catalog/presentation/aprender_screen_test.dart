import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/data/catalog_repository.dart';
import 'package:mate/features/catalog/domain/home_overview.dart';
import 'package:mate/features/catalog/domain/resume_target.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/catalog/domain/subject_overview.dart';
import 'package:mate/features/catalog/presentation/aprender_screen.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mate/features/progress/presentation/streak_providers.dart';
import 'package:mocktail/mocktail.dart';

class _MockCatalogRepository extends Mock implements CatalogRepository {}

Subject _subject(String id, String name) => Subject(id: id, name: name);

Widget _pump(List<Override> overrides) {
  return ProviderScope(
    overrides: <Override>[
      streakProvider.overrideWith((Ref ref) async => null),
      ...overrides,
    ],
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const AprenderScreen(),
    ),
  );
}

void main() {
  testWidgets('shows loading while overviews resolve',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        homeOverviewProvider.overrideWith(
          (Ref ref) => Completer<HomeOverview>().future,
        ),
      ]),
    );

    expect(find.byKey(const Key('loading')), findsOneWidget);
  });

  testWidgets('renders subject cards and the stat labels',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        homeOverviewProvider.overrideWith(
          (Ref ref) async => HomeOverview(
            subjects: <SubjectOverview>[
              SubjectOverview(
                subject: _subject('s1', 'Química'),
                trackCount: 2,
                completedLessons: 3,
                totalLessons: 8,
              ),
              SubjectOverview(
                subject: _subject('s2', 'Física'),
                trackCount: 1,
              ),
            ],
          ),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('subject-card-s1')), findsOneWidget);
    expect(find.byKey(const Key('subject-card-s2')), findsOneWidget);
    expect(find.text('3 de 8 aulas'), findsOneWidget);
    expect(find.text('1 trilha'), findsOneWidget);
  });

  testWidgets('shows the resume hero when a target exists',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        homeOverviewProvider.overrideWith(
          (Ref ref) async => HomeOverview(
            subjects: <SubjectOverview>[
              SubjectOverview(
                subject: _subject('s1', 'Química'),
                trackCount: 2,
                completedLessons: 3,
                totalLessons: 8,
              ),
            ],
            resumeTarget: const ResumeTarget(
              subjectName: 'Química',
              trackTitle: 'Química — base',
              lessonId: 'aula-4',
              lessonTitle: 'Aula 4 · Ligações químicas',
              completedLessons: 3,
              totalLessons: 8,
            ),
          ),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('resume-hero')), findsOneWidget);
    expect(find.text('Aula 4 · Ligações químicas'), findsOneWidget);
    expect(find.text('Retomar'), findsOneWidget);
  });

  testWidgets('shows the streak chip when a streak is available',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        streakProvider.overrideWith(
          (Ref ref) async => null,
        ),
        homeOverviewProvider.overrideWith(
          (Ref ref) async => HomeOverview(
            subjects: <SubjectOverview>[
              SubjectOverview(
                subject: _subject('s1', 'Química'),
                trackCount: 1,
              ),
            ],
          ),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('home-streak-chip')), findsNothing);
  });

  testWidgets('shows the empty state when there are no subjects',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        homeOverviewProvider.overrideWith(
          (Ref ref) async =>
              const HomeOverview(subjects: <SubjectOverview>[]),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('subjects-empty')), findsOneWidget);
  });

  testWidgets('shows error + retry on failure', (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        homeOverviewProvider.overrideWith(
          (Ref ref) async => throw const NetworkException(),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('error-retry')), findsOneWidget);
    expect(find.byKey(const Key('error-retry-button')), findsOneWidget);
  });

  testWidgets('retry recovers after a failing then succeeding home fetch',
      (WidgetTester tester) async {
    final _MockCatalogRepository repository = _MockCatalogRepository();
    int fetchHomeOverviewCalls = 0;
    when(() => repository.fetchHomeOverview()).thenAnswer((_) async {
      fetchHomeOverviewCalls++;
      if (fetchHomeOverviewCalls == 1) {
        throw const NetworkException();
      }
      return HomeOverview(
        subjects: <SubjectOverview>[
          SubjectOverview(
            subject: _subject('s1', 'Química'),
            trackCount: 2,
            completedLessons: 3,
            totalLessons: 8,
          ),
        ],
      );
    });

    await tester.pumpWidget(
      _pump(<Override>[
        catalogRepositoryProvider.overrideWithValue(repository),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('error-retry')), findsOneWidget);
    expect(find.byKey(const Key('subjects-list')), findsNothing);

    await tester.tap(find.byKey(const Key('error-retry-button')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('subjects-list')), findsOneWidget);
    expect(find.byKey(const Key('error-retry')), findsNothing);
  });
}
