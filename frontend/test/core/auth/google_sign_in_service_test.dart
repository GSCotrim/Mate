import 'package:flutter_test/flutter_test.dart';
import 'package:google_sign_in/google_sign_in.dart' as gsi
    show GoogleSignInException, GoogleSignInExceptionCode;
import 'package:mate/core/auth/google_sign_in_service.dart';

void main() {
  group('GoogleIdentity', () {
    test('holds the idToken', () {
      const GoogleIdentity identity = GoogleIdentity(idToken: 'tok-123');
      expect(identity.idToken, 'tok-123');
    });
  });

  group('GoogleSignInException', () {
    test('carries the message and exposes it via toString', () {
      const GoogleSignInException exception = GoogleSignInException('boom');
      expect(exception.message, 'boom');
      expect(exception.toString(), contains('boom'));
    });
  });

  group('NativeGoogleSignInService', () {
    test('returns GoogleIdentity with the id token on success', () async {
      final NativeGoogleSignInService service = NativeGoogleSignInService(
        ensureInitialized: () async {},
        authenticate: () async => 'test-id-token',
      );

      final GoogleIdentity? result = await service.signIn();

      expect(result, isNotNull);
      expect(result!.idToken, 'test-id-token');
    });

    test('returns null when the user cancels', () async {
      final NativeGoogleSignInService service = NativeGoogleSignInService(
        ensureInitialized: () async {},
        authenticate: () async => throw const gsi.GoogleSignInException(
          code: gsi.GoogleSignInExceptionCode.canceled,
        ),
      );

      final GoogleIdentity? result = await service.signIn();

      expect(result, isNull);
    });

    test('rethrows other GoogleSignInException as our exception', () async {
      final NativeGoogleSignInService service = NativeGoogleSignInService(
        ensureInitialized: () async {},
        authenticate: () async => throw const gsi.GoogleSignInException(
          code: gsi.GoogleSignInExceptionCode.unknownError,
          description: 'network failure',
        ),
      );

      await expectLater(
        service.signIn(),
        throwsA(
          isA<GoogleSignInException>().having(
            (GoogleSignInException e) => e.message,
            'message',
            contains('network failure'),
          ),
        ),
      );
    });

    test('rethrows unexpected errors as our exception', () async {
      final NativeGoogleSignInService service = NativeGoogleSignInService(
        ensureInitialized: () async {},
        authenticate: () async => throw Exception('unexpected'),
      );

      await expectLater(
        service.signIn(),
        throwsA(isA<GoogleSignInException>()),
      );
    });

    test('throws when authenticate succeeds but returns a null idToken',
        () async {
      final NativeGoogleSignInService service = NativeGoogleSignInService(
        ensureInitialized: () async {},
        authenticate: () async => null,
      );

      expect(service.signIn(), throwsA(isA<GoogleSignInException>()));
    });
  });
}
