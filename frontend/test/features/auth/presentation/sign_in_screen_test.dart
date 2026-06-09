import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/auth/auth_controller.dart';
import 'package:mate/core/auth/auth_repository.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/auth/presentation/sign_in_screen.dart';
import 'package:mocktail/mocktail.dart';

class _MockAuthRepository extends Mock implements AuthRepository {}

class _MockTokenStorage extends Mock implements TokenStorage {}

void main() {
  late _MockAuthRepository repository;
  late _MockTokenStorage tokenStorage;

  Widget appUnder() {
    return ProviderScope(
      overrides: <Override>[
        authRepositoryProvider.overrideWithValue(repository),
        tokenStorageProvider.overrideWithValue(tokenStorage),
      ],
      child: MaterialApp(
        theme: buildMateTheme(),
        home: const SignInScreen(),
      ),
    );
  }

  setUp(() {
    repository = _MockAuthRepository();
    tokenStorage = _MockTokenStorage();
  });

  testWidgets('tapping the Google button calls signInWithGoogle',
      (WidgetTester tester) async {
    when(() => repository.signInWithGoogle()).thenAnswer((_) async => true);

    await tester.pumpWidget(appUnder());
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('sign-in-google-button')));
    await tester.pumpAndSettle();

    verify(() => repository.signInWithGoogle()).called(1);
  });

  testWidgets('shows an error when signInWithGoogle throws',
      (WidgetTester tester) async {
    when(() => repository.signInWithGoogle())
        .thenThrow(Exception('boom'));

    await tester.pumpWidget(appUnder());
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('sign-in-google-button')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('sign-in-error')), findsOneWidget);
  });

  testWidgets('shows no error when signInWithGoogle is cancelled',
      (WidgetTester tester) async {
    when(() => repository.signInWithGoogle()).thenAnswer((_) async => false);

    await tester.pumpWidget(appUnder());
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('sign-in-google-button')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('sign-in-error')), findsNothing);
  });

  testWidgets('shows the spinner while signInWithGoogle is in flight',
      (WidgetTester tester) async {
    final Completer<bool> completer = Completer<bool>();
    when(() => repository.signInWithGoogle())
        .thenAnswer((_) => completer.future);

    await tester.pumpWidget(appUnder());
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('sign-in-google-button')));
    await tester.pump();

    expect(find.byType(CircularProgressIndicator), findsOneWidget);

    completer.complete(true);
    await tester.pumpAndSettle();
  });

  testWidgets('does not render the dev button in the default build',
      (WidgetTester tester) async {
    await tester.pumpWidget(appUnder());
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('sign-in-dev-button')), findsNothing);
  });
}
