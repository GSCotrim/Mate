import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/progress/domain/streak.dart';
import 'package:mate/features/progress/presentation/streak_providers.dart';
import 'package:mate/features/shell/presentation/ofensiva_screen.dart';

Widget _pump(List<Override> overrides) {
  return ProviderScope(
    overrides: overrides,
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const OfensivaScreen(),
    ),
  );
}

void main() {
  testWidgets('renders the streak hero, week strip and record',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        streakProvider.overrideWith(
          (Ref ref) async => Streak(
            currentStreak: 4,
            longestStreak: 9,
            lastActivityDate: DateTime(2026, 6, 4),
          ),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.text('Ofensiva'), findsOneWidget);
    expect(find.byKey(const Key('ofensiva-content')), findsOneWidget);
    expect(find.text('4'), findsOneWidget);
    expect(find.text('dias seguidos'), findsOneWidget);
    expect(find.textContaining('9 dias'), findsOneWidget);
  });

  testWidgets('shows the disabled treatment when no streak',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        streakProvider.overrideWith((Ref ref) async => null),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('ofensiva-disabled')), findsOneWidget);
    expect(find.byKey(const Key('ofensiva-content')), findsNothing);
  });
}
