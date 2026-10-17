import 'package:dio/dio.dart';
import 'package:flutter/foundation.dart';

import 'api_exception.dart';

class ApiClient {
  ApiClient({Dio? dio, List<Interceptor>? interceptors})
      : _dio = _configure(dio ?? Dio()) {
    if (interceptors != null) {
      _dio.interceptors.addAll(interceptors);
    }
  }

  Dio get dio => _dio;

  static const String _baseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'http://10.0.2.2:8080/api/v1',
  );

  static const Duration _timeout = Duration(seconds: 15);

  final Dio _dio;

  static String get _normalizedBaseUrl =>
      _baseUrl.endsWith('/') ? _baseUrl : '$_baseUrl/';

  static Dio _configure(Dio dio) {
    dio.options = dio.options.copyWith(
      baseUrl: _normalizedBaseUrl,
      connectTimeout: _timeout,
      receiveTimeout: _timeout,
      sendTimeout: _timeout,
      contentType: Headers.jsonContentType,
      responseType: ResponseType.json,
    );
    return dio;
  }

  Future<dynamic> get(String path, {Map<String, dynamic>? query}) {
    return _send(() => _dio.get<dynamic>(path, queryParameters: query));
  }

  Future<dynamic> post(String path, {Object? body}) {
    return _send(() => _dio.post<dynamic>(path, data: body));
  }

  Future<dynamic> patch(String path, {Object? body}) {
    return _send(() => _dio.patch<dynamic>(path, data: body));
  }

  Future<dynamic> put(String path, {Object? body}) {
    return _send(() => _dio.put<dynamic>(path, data: body));
  }

  Future<dynamic> _send(Future<Response<dynamic>> Function() request) async {
    try {
      final Response<dynamic> response = await request();
      return response.data;
    } on DioException catch (error) {
      // DIAGNOSTIC SB-26 — REMOVE
      debugPrint('[DIAG] request FAILED: ${error.requestOptions.method} '
          '${error.requestOptions.path} type=${error.type} '
          'status=${error.response?.statusCode} msg=${error.message} '
          'body=${error.response?.data}');
      throw _mapException(error);
    }
  }

  ApiException _mapException(DioException error) {
    switch (error.type) {
      case DioExceptionType.connectionError:
      case DioExceptionType.connectionTimeout:
      case DioExceptionType.sendTimeout:
      case DioExceptionType.receiveTimeout:
        return const NetworkException();
      case DioExceptionType.badResponse:
        return _mapStatus(error);
      case DioExceptionType.cancel:
      case DioExceptionType.badCertificate:
      case DioExceptionType.unknown:
        if (error.error is Exception && error.response == null) {
          return const NetworkException();
        }
        return ServerException(error.message ?? 'Server error.');
    }
  }

  ApiException _mapStatus(DioException error) {
    final int? status = error.response?.statusCode;
    switch (status) {
      case 400:
        final Object? data = error.response?.data;
        final Object? message = data is Map ? data['message'] : null;
        return message is String && message.isNotEmpty
            ? BadRequestException(message)
            : const BadRequestException();
      case 401:
        return const UnauthorizedException();
      case 404:
        return const NotFoundException();
      default:
        return ServerException(error.message ?? 'Server error.');
    }
  }
}
