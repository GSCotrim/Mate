import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/progress/domain/streak.dart';
import 'package:mate/features/progress/presentation/streak_providers.dart';
import 'package:mate/features/progress/presentation/streak_widget.dart';

Widget _pump(List<Override> overrides) {
  return ProviderScope(
    overrides: overrides,
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const Scaffold(body: StreakWidget()),
    ),
  );
}

void main() {
  testWidgets('renders the streak when present', (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        streakProvider.overrideWith(
          (Ref ref) async => Streak(
            currentStreak: 7,
            longestStreak: 12,
            lastActivityDate: DateTime(2026, 6, 4),
          ),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('streak-widget')), findsOneWidget);
    expect(find.text('7'), findsOneWidget);
  });

  testWidgets('renders nothing when the feature is unavailable (null)',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        streakProvider.overrideWith((Ref ref) async => null),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('streak-widget')), findsNothing);
  });

  testWidgets('renders nothing on a real error', (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        streakProvider.overrideWith(
          (Ref ref) async => throw const NetworkException(),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('streak-widget')), findsNothing);
  });

  testWidgets('renders nothing (no layout-shifting spinner) while loading',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        streakProvider.overrideWith(
          (Ref ref) => Completer<Streak?>().future,
        ),
      ]),
    );

    expect(find.byKey(const Key('streak-widget')), findsNothing);
    expect(find.byType(CircularProgressIndicator), findsNothing);
  });
}
