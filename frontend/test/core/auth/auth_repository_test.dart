import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_client.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/auth/auth_repository.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mocktail/mocktail.dart';

class _MockApiClient extends Mock implements ApiClient {}

class _MockTokenStorage extends Mock implements TokenStorage {}

void main() {
  late _MockApiClient apiClient;
  late _MockTokenStorage tokenStorage;
  late AuthRepository repository;

  setUp(() {
    apiClient = _MockApiClient();
    tokenStorage = _MockTokenStorage();
    repository = AuthRepository(
      apiClient: apiClient,
      tokenStorage: tokenStorage,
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
}
