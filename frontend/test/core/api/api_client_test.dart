import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_client.dart';
import 'package:mate/core/api/api_exception.dart';

typedef _Responder = ResponseBody Function(RequestOptions options);

class _FakeHttpClientAdapter implements HttpClientAdapter {
  _FakeHttpClientAdapter(this._responder);

  final _Responder _responder;
  RequestOptions? lastRequest;

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<List<int>>? requestStream,
    Future<void>? cancelFuture,
  ) async {
    lastRequest = options;
    return _responder(options);
  }

  @override
  void close({bool force = false}) {}
}

ResponseBody _jsonResponse(int statusCode, Object? body) {
  return ResponseBody.fromString(
    jsonEncode(body),
    statusCode,
    headers: <String, List<String>>{
      Headers.contentTypeHeader: <String>[Headers.jsonContentType],
    },
  );
}

ApiClient _clientReturning(_Responder responder) {
  final Dio dio = Dio();
  dio.httpClientAdapter = _FakeHttpClientAdapter(responder);
  return ApiClient(dio: dio);
}

void main() {
  group('ApiClient error mapping', () {
    test('404 maps to NotFoundException', () async {
      final ApiClient client = _clientReturning(
        (_) => _jsonResponse(404, <String, dynamic>{'error': 'nope'}),
      );

      await expectLater(
        client.get('subjects'),
        throwsA(isA<NotFoundException>()),
      );
    });

    test('500 maps to ServerException', () async {
      final ApiClient client = _clientReturning(
        (_) => _jsonResponse(500, <String, dynamic>{'error': 'boom'}),
      );

      await expectLater(
        client.get('subjects'),
        throwsA(isA<ServerException>()),
      );
    });

    test('other non-2xx maps to ServerException', () async {
      final ApiClient client = _clientReturning(
        (_) => _jsonResponse(418, <String, dynamic>{'error': 'teapot'}),
      );

      await expectLater(
        client.get('subjects'),
        throwsA(isA<ServerException>()),
      );
    });

    test('400 with a JSON body maps to BadRequestException with the body '
        'message', () async {
      final ApiClient client = _clientReturning(
        (_) => _jsonResponse(400, <String, dynamic>{
          'message': 'Block x does not belong to lesson y',
        }),
      );

      await expectLater(
        client.get('subjects'),
        throwsA(
          isA<BadRequestException>().having(
            (BadRequestException exception) => exception.message,
            'message',
            'Block x does not belong to lesson y',
          ),
        ),
      );
    });

    test('400 with a non-JSON body maps to BadRequestException with the '
        'generic fallback', () async {
      final ApiClient client = _clientReturning(
        (_) => ResponseBody.fromString(
          'not json',
          400,
          headers: <String, List<String>>{
            Headers.contentTypeHeader: <String>['text/plain'],
          },
        ),
      );

      await expectLater(
        client.get('subjects'),
        throwsA(
          isA<BadRequestException>().having(
            (BadRequestException exception) => exception.message,
            'message',
            'Bad request.',
          ),
        ),
      );
    });

    test('connection error maps to NetworkException', () async {
      final Dio dio = Dio();
      dio.httpClientAdapter = _FakeHttpClientAdapter((RequestOptions options) {
        throw DioException(
          requestOptions: options,
          type: DioExceptionType.connectionError,
        );
      });
      final ApiClient client = ApiClient(dio: dio);

      await expectLater(
        client.get('subjects'),
        throwsA(isA<NetworkException>()),
      );
    });

    test('connection timeout maps to NetworkException', () async {
      final Dio dio = Dio();
      dio.httpClientAdapter = _FakeHttpClientAdapter((RequestOptions options) {
        throw DioException(
          requestOptions: options,
          type: DioExceptionType.connectionTimeout,
        );
      });
      final ApiClient client = ApiClient(dio: dio);

      await expectLater(
        client.get('subjects'),
        throwsA(isA<NetworkException>()),
      );
    });
  });

  group('ApiClient success', () {
    test('200 returns the decoded JSON body', () async {
      final ApiClient client = _clientReturning(
        (_) => _jsonResponse(200, <String, dynamic>{
          'id': '42',
          'name': 'Chemistry',
        }),
      );

      final dynamic result = await client.get('subjects');

      expect(result, isA<Map<String, dynamic>>());
      expect(result['name'], 'Chemistry');
    });

    test('200 returns a decoded JSON list body', () async {
      final ApiClient client = _clientReturning(
        (_) => _jsonResponse(200, <dynamic>[
          <String, dynamic>{'id': '1'},
        ]),
      );

      final dynamic result = await client.get('subjects');

      expect(result, isA<List<dynamic>>());
      expect((result as List<dynamic>).length, 1);
    });
  });

  group('ApiClient timeouts', () {
    test('sendTimeout equals the 15-second timeout constant', () {
      final ApiClient client = ApiClient(dio: Dio());
      expect(client.dio.options.sendTimeout, const Duration(seconds: 15));
    });
  });

  group('ApiClient base URL resolution', () {
    test('relative path resolves under the /api/v1 base for get', () async {
      late RequestOptions captured;
      final Dio dio = Dio();
      dio.httpClientAdapter = _FakeHttpClientAdapter((RequestOptions options) {
        captured = options;
        return _jsonResponse(200, <String, dynamic>{});
      });
      final ApiClient client = ApiClient(dio: dio);

      await client.get('subjects');

      expect(
        captured.uri.toString(),
        'http://10.0.2.2:8080/api/v1/subjects',
      );
    });

    test('relative path resolves under the /api/v1 base for post', () async {
      late RequestOptions captured;
      final Dio dio = Dio();
      dio.httpClientAdapter = _FakeHttpClientAdapter((RequestOptions options) {
        captured = options;
        return _jsonResponse(200, <String, dynamic>{});
      });
      final ApiClient client = ApiClient(dio: dio);

      await client.post('exercises/abc/answer', body: <String, dynamic>{
        'optionId': 'x',
      });

      expect(
        captured.uri.toString(),
        'http://10.0.2.2:8080/api/v1/exercises/abc/answer',
      );
      expect(captured.method, 'POST');
    });

    test('relative path resolves under the /api/v1 base for put', () async {
      late RequestOptions captured;
      final Dio dio = Dio();
      dio.httpClientAdapter = _FakeHttpClientAdapter((RequestOptions options) {
        captured = options;
        return _jsonResponse(204, <String, dynamic>{});
      });
      final ApiClient client = ApiClient(dio: dio);

      await client.put('lessons/abc/position', body: <String, dynamic>{
        'blockId': 'b1',
      });

      expect(
        captured.uri.toString(),
        'http://10.0.2.2:8080/api/v1/lessons/abc/position',
      );
      expect(captured.method, 'PUT');
    });

    test('nested relative path with query resolves correctly', () async {
      late RequestOptions captured;
      final Dio dio = Dio();
      dio.httpClientAdapter = _FakeHttpClientAdapter((RequestOptions options) {
        captured = options;
        return _jsonResponse(200, <String, dynamic>{});
      });
      final ApiClient client = ApiClient(dio: dio);

      await client.get('lessons/123', query: <String, dynamic>{'expand': '1'});

      expect(
        captured.uri.toString(),
        'http://10.0.2.2:8080/api/v1/lessons/123?expand=1',
      );
    });
  });
}
