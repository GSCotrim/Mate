import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mocktail/mocktail.dart';

class _MockSecureStorage extends Mock implements FlutterSecureStorage {}

void main() {
  late _MockSecureStorage secureStorage;
  late TokenStorage tokenStorage;

  setUp(() {
    secureStorage = _MockSecureStorage();
    tokenStorage = TokenStorage(secureStorage: secureStorage);
  });

  test('readAccess returns the stored access token', () async {
    when(() => secureStorage.read(key: 'mate.accessToken'))
        .thenAnswer((_) async => 'access-1');

    final String? token = await tokenStorage.readAccess();

    expect(token, 'access-1');
  });

  test('readRefresh returns the stored refresh token', () async {
    when(() => secureStorage.read(key: 'mate.refreshToken'))
        .thenAnswer((_) async => 'refresh-1');

    final String? token = await tokenStorage.readRefresh();

    expect(token, 'refresh-1');
  });

  test('write persists both access and refresh tokens', () async {
    when(() => secureStorage.write(
          key: any(named: 'key'),
          value: any(named: 'value'),
        )).thenAnswer((_) async {});

    await tokenStorage.write(access: 'access-2', refresh: 'refresh-2');

    verify(() => secureStorage.write(
          key: 'mate.accessToken',
          value: 'access-2',
        )).called(1);
    verify(() => secureStorage.write(
          key: 'mate.refreshToken',
          value: 'refresh-2',
        )).called(1);
  });

  test('clear deletes both tokens', () async {
    when(() => secureStorage.delete(key: any(named: 'key')))
        .thenAnswer((_) async {});

    await tokenStorage.clear();

    verify(() => secureStorage.delete(key: 'mate.accessToken')).called(1);
    verify(() => secureStorage.delete(key: 'mate.refreshToken')).called(1);
  });

  test('readAccess returns the just-written token from memory without reading storage',
      () async {
    when(() => secureStorage.write(
          key: any(named: 'key'),
          value: any(named: 'value'),
        )).thenAnswer((_) async {});

    await tokenStorage.write(access: 'fresh-access', refresh: 'fresh-refresh');
    final String? access = await tokenStorage.readAccess();
    final String? refresh = await tokenStorage.readRefresh();

    expect(access, 'fresh-access');
    expect(refresh, 'fresh-refresh');
    verifyNever(() => secureStorage.read(key: any(named: 'key')));
  });
}
