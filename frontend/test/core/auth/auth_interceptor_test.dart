import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_exception.dart';
import 'package:mate/core/auth/auth_interceptor.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mocktail/mocktail.dart';

class _MockTokenStorage extends Mock implements TokenStorage {}

typedef _Responder = ResponseBody Function(RequestOptions options);

class _ScriptedAdapter implements HttpClientAdapter {
  _ScriptedAdapter(this._responder);

  final _Responder _responder;
  final List<RequestOptions> requests = <RequestOptions>[];

  int countFor(String path) =>
      requests.where((RequestOptions o) => o.path == path).length;

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<List<int>>? requestStream,
    Future<void>? cancelFuture,
  ) async {
    requests.add(options);
    return _responder(options);
  }

  @override
  void close({bool force = false}) {}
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

void main() {
  late _MockTokenStorage tokenStorage;

  setUp(() {
    tokenStorage = _MockTokenStorage();
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => 'access-old');
    when(() => tokenStorage.clear()).thenAnswer((_) async {});
  });

  Dio buildDio({
    required _ScriptedAdapter adapter,
    required Future<String> Function() onRefresh,
    required void Function() onAuthFailure,
  }) {
    final Dio dio = Dio(BaseOptions(baseUrl: 'https://api.test/v1/'));
    dio.interceptors.add(
      AuthInterceptor(
        dio: dio,
        tokenStorage: tokenStorage,
        refresh: onRefresh,
        onAuthFailure: onAuthFailure,
      ),
    );
    dio.httpClientAdapter = adapter;
    return dio;
  }

  test('attaches the bearer token on a protected request', () async {
    late RequestOptions captured;
    final _ScriptedAdapter adapter = _ScriptedAdapter((RequestOptions o) {
      captured = o;
      return _json(200, <String, dynamic>{'ok': true});
    });
    final Dio dio = buildDio(
      adapter: adapter,
      onRefresh: () async => 'access-new',
      onAuthFailure: () {},
    );

    await dio.get<dynamic>('subjects');

    expect(captured.headers['Authorization'], 'Bearer access-old');
  });

  test('does not attach a bearer token on dev/login', () async {
    late RequestOptions captured;
    final _ScriptedAdapter adapter = _ScriptedAdapter((RequestOptions o) {
      captured = o;
      return _json(200, <String, dynamic>{'ok': true});
    });
    final Dio dio = buildDio(
      adapter: adapter,
      onRefresh: () async => 'access-new',
      onAuthFailure: () {},
    );

    await dio.post<dynamic>('dev/login');

    expect(captured.headers.containsKey('Authorization'), isFalse);
  });

  test('401 then 200: refreshes once and the retried request succeeds',
      () async {
    int refreshCalls = 0;
    final _ScriptedAdapter adapter = _ScriptedAdapter((RequestOptions o) {
      if (o.headers['Authorization'] == 'Bearer access-old') {
        return _json(401, <String, dynamic>{'error': 'expired'});
      }
      return _json(200, <String, dynamic>{'ok': true});
    });
    final Dio dio = buildDio(
      adapter: adapter,
      onRefresh: () async {
        refreshCalls++;
        when(() => tokenStorage.readAccess())
            .thenAnswer((_) async => 'access-new');
        return 'access-new';
      },
      onAuthFailure: () {},
    );

    final Response<dynamic> response = await dio.get<dynamic>('subjects');

    expect(response.statusCode, 200);
    expect(refreshCalls, 1);
    expect(adapter.countFor('subjects'), 2);
  });

  test('concurrent 401s trigger exactly one refresh and all retries succeed',
      () async {
    int refreshCalls = 0;
    final _ScriptedAdapter adapter = _ScriptedAdapter((RequestOptions o) {
      if (o.headers['Authorization'] == 'Bearer access-old') {
        return _json(401, <String, dynamic>{'error': 'expired'});
      }
      return _json(200, <String, dynamic>{'ok': true});
    });
    final Dio dio = buildDio(
      adapter: adapter,
      onRefresh: () async {
        refreshCalls++;
        await Future<void>.delayed(const Duration(milliseconds: 20));
        when(() => tokenStorage.readAccess())
            .thenAnswer((_) async => 'access-new');
        return 'access-new';
      },
      onAuthFailure: () {},
    );

    final List<Future<Response<dynamic>>> pending = <Future<Response<dynamic>>>[
      dio.get<dynamic>('subjects'),
      dio.get<dynamic>('tracks'),
      dio.get<dynamic>('lessons/1'),
    ];
    final List<Response<dynamic>> responses = await Future.wait(pending);

    expect(responses.every((Response<dynamic> r) => r.statusCode == 200),
        isTrue);
    expect(refreshCalls, 1);
  });

  test('refresh failure clears tokens, signals auth failure, throws 401',
      () async {
    bool authFailed = false;
    final _ScriptedAdapter adapter = _ScriptedAdapter((RequestOptions o) {
      return _json(401, <String, dynamic>{'error': 'expired'});
    });
    final Dio dio = buildDio(
      adapter: adapter,
      onRefresh: () async {
        throw const UnauthorizedException();
      },
      onAuthFailure: () {
        authFailed = true;
      },
    );

    await expectLater(
      dio.get<dynamic>('subjects'),
      throwsA(
        isA<DioException>().having(
          (DioException e) => e.error,
          'error',
          isA<UnauthorizedException>(),
        ),
      ),
    );

    expect(authFailed, isTrue);
    verify(() => tokenStorage.clear()).called(1);
  });

  test('does not refresh on a 401 from the google exchange endpoint',
      () async {
    int refreshCalls = 0;
    bool authFailed = false;
    final _ScriptedAdapter adapter = _ScriptedAdapter((RequestOptions o) {
      return _json(401, <String, dynamic>{'error': 'invalid'});
    });
    final Dio dio = buildDio(
      adapter: adapter,
      onRefresh: () async {
        refreshCalls++;
        return 'access-new';
      },
      onAuthFailure: () {
        authFailed = true;
      },
    );

    await expectLater(
      dio.post<dynamic>('users/oauth/google/exchange'),
      throwsA(isA<DioException>()),
    );

    expect(refreshCalls, 0);
    expect(authFailed, isFalse);
    expect(adapter.countFor('users/oauth/google/exchange'), 1);
  });
}
