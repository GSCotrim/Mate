import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/profile/presentation/profile_providers.dart';
import 'package:mate/features/progress/domain/streak.dart';
import 'package:mate/features/progress/presentation/streak_providers.dart';
import 'package:mate/features/shell/presentation/perfil_screen.dart';

Widget _pump(List<Override> overrides) {
  return ProviderScope(
    overrides: <Override>[
      streakProvider.overrideWith((Ref ref) async => null),
      ...overrides,
    ],
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const PerfilScreen(),
    ),
  );
}

void main() {
  testWidgets('renders the profile header, sections and sign-out',
      (WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    await tester.pumpWidget(
      _pump(<Override>[
        userDisplayNameProvider.overrideWithValue('Ana Souza'),
        userEmailProvider.overrideWithValue('ana.souza@gmail.com'),
        userOrganizationProvider
            .overrideWithValue('Cursinho Popular de Paraisópolis'),
        streakProvider.overrideWith(
          (Ref ref) async => Streak(currentStreak: 7, longestStreak: 9),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('perfil-list')), findsOneWidget);
    expect(find.text('Perfil'), findsOneWidget);
    expect(find.text('Ana Souza'), findsOneWidget);
    expect(find.text('Cursinho Popular de Paraisópolis'), findsOneWidget);
    expect(find.text('Conectada com Google'), findsOneWidget);
    expect(find.text('CONTA'), findsOneWidget);
    expect(find.text('SOBRE'), findsOneWidget);
    expect(find.text('Sair'), findsOneWidget);
    expect(find.byKey(const Key('sign-out-button')), findsOneWidget);
  });
}
