import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/auth/auth_controller.dart';
import 'package:mate/core/auth/google_sign_in_service.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mate/features/catalog/domain/home_overview.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mocktail/mocktail.dart';

const String _homeOverviewPath = 'home/overview';
const String _refreshPath = 'users/refresh';
const String _authorizationHeader = 'Authorization';
const String _expiredAccess = 'access-expired';
const String _freshAccess = 'access-fresh';
const String _storedRefresh = 'refresh-stored';
const String _freshRefresh = 'refresh-fresh';
const String _freshAuthorization = 'Bearer $_freshAccess';
const int _ok = 200;
const int _unauthorized = 401;
const int _singleRequest = 1;

const Map<String, dynamic> _freshTokens = <String, dynamic>{
  'accessToken': _freshAccess,
  'refreshToken': _freshRefresh,
};

const Map<String, dynamic> _emptyHomeOverview = <String, dynamic>{
  'subjects': <dynamic>[],
};

class _MockGoogleSignInService extends Mock implements GoogleSignInService {}

class _InMemoryTokenStorage implements TokenStorage {
  _InMemoryTokenStorage({this.access, this.refresh});

  String? access;
  String? refresh;

  @override
  Future<String?> readAccess() async => access;

  @override
  Future<String?> readRefresh() async => refresh;

  @override
  Future<void> write({required String access, required String refresh}) async {
    this.access = access;
    this.refresh = refresh;
  }

  @override
  Future<void> clear() async {
    access = null;
    refresh = null;
  }
}

class _BackendAdapter implements HttpClientAdapter {
  _BackendAdapter({required this.acceptsStoredRefreshToken});

  final bool acceptsStoredRefreshToken;
  final List<String> _requestedPaths = <String>[];

  int get refreshRequestCount {
    return _requestedPaths.where((String path) => path == _refreshPath).length;
  }

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<List<int>>? requestStream,
    Future<void>? cancelFuture,
  ) async {
    _requestedPaths.add(options.path);
    switch (options.path) {
      case _refreshPath:
        return acceptsStoredRefreshToken
            ? _json(_ok, _freshTokens)
            : _json(_unauthorized, null);
      case _homeOverviewPath:
        return _carriesFreshAccess(options)
            ? _json(_ok, _emptyHomeOverview)
            : _json(_unauthorized, null);
    }
    throw StateError('Unexpected request: ${options.path}');
  }

  @override
  void close({bool force = false}) {}

  bool _carriesFreshAccess(RequestOptions options) {
    return options.headers[_authorizationHeader] == _freshAuthorization;
  }

  ResponseBody _json(int status, Object? body) {
    return ResponseBody.fromString(
      jsonEncode(body),
      status,
      headers: <String, List<String>>{
        Headers.contentTypeHeader: <String>[Headers.jsonContentType],
      },
    );
  }
}

void main() {
  late _InMemoryTokenStorage tokenStorage;

  void connectBackend(ProviderContainer container, _BackendAdapter backend) {
    container.read(apiClientProvider).dio.httpClientAdapter = backend;
    container.read(unauthenticatedApiClientProvider).dio.httpClientAdapter =
        backend;
  }

  Future<ProviderContainer> containerWithExpiredAccessToken(
    _BackendAdapter backend,
  ) async {
    final ProviderContainer container = ProviderContainer(
      overrides: <Override>[
        tokenStorageProvider.overrideWithValue(tokenStorage),
        googleSignInServiceProvider
            .overrideWithValue(_MockGoogleSignInService()),
      ],
    );
    addTearDown(container.dispose);
    connectBackend(container, backend);
    await container.read(authControllerProvider.notifier).init();
    return container;
  }

  setUp(() {
    tokenStorage = _InMemoryTokenStorage(
      access: _expiredAccess,
      refresh: _storedRefresh,
    );
  });

  test('refreshes an expired access token and retries the request', () async {
    final _BackendAdapter backend =
        _BackendAdapter(acceptsStoredRefreshToken: true);
    final ProviderContainer container =
        await containerWithExpiredAccessToken(backend);

    final HomeOverview overview =
        await container.read(homeOverviewProvider.future);

    expect(overview.subjects, isEmpty);
    expect(backend.refreshRequestCount, _singleRequest);
    expect(tokenStorage.access, _freshAccess);
    expect(tokenStorage.refresh, _freshRefresh);
    expect(container.read(authControllerProvider), AuthState.signedIn);
  });

  test('signs out when the stored refresh token is rejected', () async {
    final _BackendAdapter backend =
        _BackendAdapter(acceptsStoredRefreshToken: false);
    final ProviderContainer container =
        await containerWithExpiredAccessToken(backend);

    await expectLater(
      container.read(homeOverviewProvider.future),
      throwsA(isA<ServerException>()),
    );

    expect(backend.refreshRequestCount, _singleRequest);
    expect(tokenStorage.access, isNull);
    expect(tokenStorage.refresh, isNull);
    expect(container.read(authControllerProvider), AuthState.signedOut);
  });
}
