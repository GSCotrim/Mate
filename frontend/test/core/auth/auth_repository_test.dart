import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_client.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/auth/auth_repository.dart';
import 'package:mate/core/auth/google_sign_in_service.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mocktail/mocktail.dart';

class _MockApiClient extends Mock implements ApiClient {}

class _MockTokenStorage extends Mock implements TokenStorage {}

class _MockGoogleSignInService extends Mock implements GoogleSignInService {}

void main() {
  late _MockApiClient apiClient;
  late _MockTokenStorage tokenStorage;
  late _MockGoogleSignInService googleSignInService;
  late AuthRepository repository;

  setUp(() {
    apiClient = _MockApiClient();
    tokenStorage = _MockTokenStorage();
    googleSignInService = _MockGoogleSignInService();
    repository = AuthRepository(
      apiClient: apiClient,
      tokenStorage: tokenStorage,
      googleSignInService: googleSignInService,
      platformName: 'ANDROID',
    );
    when(() => tokenStorage.write(
          access: any(named: 'access'),
          refresh: any(named: 'refresh'),
        )).thenAnswer((_) async {});
    when(() => tokenStorage.clear()).thenAnswer((_) async {});
  });

  group('devSignIn', () {
    test('posts to dev/login and stores the returned pair', () async {
      when(() => apiClient.post('dev/login')).thenAnswer(
        (_) async => <String, dynamic>{
          'accessToken': 'a1',
          'refreshToken': 'r1',
        },
      );

      await repository.devSignIn();

      verify(() => apiClient.post('dev/login')).called(1);
      verify(() => tokenStorage.write(access: 'a1', refresh: 'r1')).called(1);
    });
  });

  group('refresh', () {
    test('sends the stored refresh token and stores the rotated pair',
        () async {
      when(() => tokenStorage.readRefresh()).thenAnswer((_) async => 'r1');
      when(() => apiClient.post('users/refresh',
          body: <String, dynamic>{'refreshToken': 'r1'})).thenAnswer(
        (_) async => <String, dynamic>{
          'accessToken': 'a2',
          'refreshToken': 'r2',
        },
      );

      final String newAccess = await repository.refresh();

      expect(newAccess, 'a2');
      verify(() => tokenStorage.write(access: 'a2', refresh: 'r2')).called(1);
    });

    test('throws UnauthorizedException when there is no stored refresh token',
        () async {
      when(() => tokenStorage.readRefresh()).thenAnswer((_) async => null);

      await expectLater(
        repository.refresh(),
        throwsA(isA<UnauthorizedException>()),
      );
      verifyNever(() => apiClient.post(any(), body: any(named: 'body')));
    });

    test('propagates failure when the refresh call fails', () async {
      when(() => tokenStorage.readRefresh()).thenAnswer((_) async => 'r1');
      when(() => apiClient.post('users/refresh',
              body: any(named: 'body')))
          .thenThrow(const UnauthorizedException());

      await expectLater(
        repository.refresh(),
        throwsA(isA<UnauthorizedException>()),
      );
    });
  });

  group('signOut', () {
    test('posts logout with the refresh token then clears storage', () async {
      when(() => tokenStorage.readRefresh()).thenAnswer((_) async => 'r1');
      when(() => apiClient.post('users/logout',
          body: <String, dynamic>{'refreshToken': 'r1'})).thenAnswer(
        (_) async => null,
      );

      await repository.signOut();

      verify(() => apiClient.post('users/logout',
          body: <String, dynamic>{'refreshToken': 'r1'})).called(1);
      verify(() => tokenStorage.clear()).called(1);
    });

    test('clears storage even when the logout call fails', () async {
      when(() => tokenStorage.readRefresh()).thenAnswer((_) async => 'r1');
      when(() => apiClient.post('users/logout', body: any(named: 'body')))
          .thenThrow(const NetworkException());

      await repository.signOut();

      verify(() => tokenStorage.clear()).called(1);
    });

    test('clears storage without posting when there is no refresh token',
        () async {
      when(() => tokenStorage.readRefresh()).thenAnswer((_) async => null);

      await repository.signOut();

      verifyNever(() => apiClient.post(any(), body: any(named: 'body')));
      verify(() => tokenStorage.clear()).called(1);
    });
  });

  group('signInWithGoogle', () {
    test('exchanges the authorization and stores the returned pair', () async {
      when(() => googleSignInService.authorize()).thenAnswer(
        (_) async => const GoogleAuthorization(code: 'c1', codeVerifier: 'v1'),
      );
      when(() => apiClient.post('users/oauth/google/exchange',
          body: <String, dynamic>{
            'code': 'c1',
            'codeVerifier': 'v1',
            'platform': 'ANDROID',
          })).thenAnswer(
        (_) async => <String, dynamic>{
          'accessToken': 'a1',
          'refreshToken': 'r1',
        },
      );

      final bool result = await repository.signInWithGoogle();

      expect(result, isTrue);
      verify(() => tokenStorage.write(access: 'a1', refresh: 'r1')).called(1);
    });

    test('uses the host platform name when none is provided', () async {
      final AuthRepository defaultRepository = AuthRepository(
        apiClient: apiClient,
        tokenStorage: tokenStorage,
        googleSignInService: googleSignInService,
      );
      when(() => googleSignInService.authorize()).thenAnswer(
        (_) async => const GoogleAuthorization(code: 'c', codeVerifier: 'v'),
      );
      when(() => apiClient.post('users/oauth/google/exchange',
          body: any(named: 'body'))).thenAnswer(
        (_) async => <String, dynamic>{
          'accessToken': 'a',
          'refreshToken': 'r',
        },
      );

      final bool result = await defaultRepository.signInWithGoogle();

      expect(result, isTrue);
      final Map<String, dynamic> body = verify(() => apiClient.post(
            'users/oauth/google/exchange',
            body: captureAny(named: 'body'),
          )).captured.single as Map<String, dynamic>;
      expect(<String>['ANDROID', 'IOS'], contains(body['platform']));
    });

    test('returns false and does nothing when the user cancels', () async {
      when(() => googleSignInService.authorize()).thenAnswer((_) async => null);

      final bool result = await repository.signInWithGoogle();

      expect(result, isFalse);
      verifyNever(() => apiClient.post(any(), body: any(named: 'body')));
      verifyNever(() => tokenStorage.write(
            access: any(named: 'access'),
            refresh: any(named: 'refresh'),
          ));
    });

    test('propagates GoogleSignInException without writing tokens', () async {
      when(() => googleSignInService.authorize())
          .thenThrow(const GoogleSignInException('boom'));

      await expectLater(
        repository.signInWithGoogle(),
        throwsA(isA<GoogleSignInException>()),
      );
      verifyNever(() => tokenStorage.write(
            access: any(named: 'access'),
            refresh: any(named: 'refresh'),
          ));
    });

    test('propagates an exchange failure without writing tokens', () async {
      when(() => googleSignInService.authorize()).thenAnswer(
        (_) async => const GoogleAuthorization(code: 'c1', codeVerifier: 'v1'),
      );
      when(() => apiClient.post('users/oauth/google/exchange',
              body: any(named: 'body')))
          .thenThrow(const UnauthorizedException());

      await expectLater(
        repository.signInWithGoogle(),
        throwsA(isA<UnauthorizedException>()),
      );
      verifyNever(() => tokenStorage.write(
            access: any(named: 'access'),
            refresh: any(named: 'refresh'),
          ));
    });
  });
}
