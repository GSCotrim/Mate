import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/app.dart';
import 'package:mate/core/auth/auth_controller.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mocktail/mocktail.dart';

class _MockSecureStorage extends Mock implements FlutterSecureStorage {}

void main() {
  testWidgets('unauthenticated app shows the dev sign-in screen',
      (WidgetTester tester) async {
    final _MockSecureStorage secureStorage = _MockSecureStorage();
    when(() => secureStorage.read(key: any(named: 'key')))
        .thenAnswer((_) async => null);

    await tester.pumpWidget(
      ProviderScope(
        overrides: <Override>[
          tokenStorageProvider.overrideWithValue(
            TokenStorage(secureStorage: secureStorage),
          ),
        ],
        child: const MateApp(),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('sign-in-wordmark')), findsOneWidget);
    expect(find.byKey(const Key('sign-in-google-button')), findsOneWidget);
  });
}
