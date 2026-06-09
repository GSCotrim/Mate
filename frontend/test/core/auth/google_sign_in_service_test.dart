import 'package:flutter/services.dart';
import 'package:flutter_appauth/flutter_appauth.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/auth/google_sign_in_service.dart';
import 'package:mocktail/mocktail.dart';

class _MockFlutterAppAuth extends Mock implements FlutterAppAuth {}

class _FakeAuthorizationRequest extends Fake implements AuthorizationRequest {}

FlutterAppAuthUserCancelledException _cancelled() {
  return FlutterAppAuthUserCancelledException(
    code: 'user_cancelled',
    platformErrorDetails: FlutterAppAuthPlatformErrorDetails(),
  );
}

void main() {
  setUpAll(() {
    registerFallbackValue(_FakeAuthorizationRequest());
  });

  group('GoogleAuthorization', () {
    test('holds code and codeVerifier', () {
      const GoogleAuthorization authorization = GoogleAuthorization(
        code: 'the-code',
        codeVerifier: 'the-verifier',
      );

      expect(authorization.code, 'the-code');
      expect(authorization.codeVerifier, 'the-verifier');
    });
  });

  group('GoogleSignInException', () {
    test('carries the message and exposes it via toString', () {
      const GoogleSignInException exception =
          GoogleSignInException('boom');

      expect(exception.message, 'boom');
      expect(exception.toString(), contains('boom'));
    });
  });

  group('AppAuthGoogleSignInService.authorize', () {
    late _MockFlutterAppAuth appAuth;
    late AppAuthGoogleSignInService service;

    setUp(() {
      appAuth = _MockFlutterAppAuth();
      service = AppAuthGoogleSignInService(
        clientId: 'client-id',
        redirectUri: 'app://redirect',
        appAuth: appAuth,
      );
    });

    test('returns GoogleAuthorization on success', () async {
      when(() => appAuth.authorize(any())).thenAnswer(
        (_) async => const AuthorizationResponse(
          authorizationCode: 'auth-code',
          codeVerifier: 'verifier',
        ),
      );

      final GoogleAuthorization? result = await service.authorize();

      expect(result, isNotNull);
      expect(result!.code, 'auth-code');
      expect(result.codeVerifier, 'verifier');
    });

    test('returns null when the user cancels', () async {
      when(() => appAuth.authorize(any())).thenThrow(_cancelled());

      final GoogleAuthorization? result = await service.authorize();

      expect(result, isNull);
    });

    test('returns null when code or verifier is missing', () async {
      when(() => appAuth.authorize(any()))
          .thenAnswer((_) async => const AuthorizationResponse());

      final GoogleAuthorization? result = await service.authorize();

      expect(result, isNull);
    });

    test('throws GoogleSignInException on other PlatformException', () async {
      when(() => appAuth.authorize(any())).thenThrow(
        PlatformException(code: 'oops', message: 'something failed'),
      );

      await expectLater(
        service.authorize(),
        throwsA(
          isA<GoogleSignInException>().having(
            (GoogleSignInException e) => e.message,
            'message',
            'something failed',
          ),
        ),
      );
    });
  });
}
