import 'package:dio/dio.dart';
import 'package:flutter/foundation.dart';

import '../api/api_exception.dart';
import 'token_storage.dart';

const Set<String> _unauthenticatedPaths = <String>{
  'dev/login',
  'users/refresh',
  'users/logout',
  'users/oauth/google',
};

const String _authorizationHeader = 'Authorization';
const String _retriedFlag = 'mate.authRetried';

class AuthInterceptor extends Interceptor {
  AuthInterceptor({
    required Dio dio,
    required TokenStorage tokenStorage,
    required Future<String> Function() refresh,
    required void Function() onAuthFailure,
  })  : _dio = dio,
        _tokenStorage = tokenStorage,
        _refresh = refresh,
        _onAuthFailure = onAuthFailure;

  final Dio _dio;
  final TokenStorage _tokenStorage;
  final Future<String> Function() _refresh;
  final void Function() _onAuthFailure;

  Future<String>? _inFlightRefresh;

  @override
  Future<void> onRequest(
    RequestOptions options,
    RequestInterceptorHandler handler,
  ) async {
    if (!_isUnauthenticated(options)) {
      final String? access = await _tokenStorage.readAccess();
      if (access != null && access.isNotEmpty) {
        options.headers[_authorizationHeader] = 'Bearer $access';
      }
    }
    handler.next(options);
  }

  @override
  Future<void> onError(
    DioException err,
    ErrorInterceptorHandler handler,
  ) async {
    final RequestOptions request = err.requestOptions;
    final bool refreshable = err.response?.statusCode == 401 &&
        !_isUnauthenticated(request) &&
        request.extra[_retriedFlag] != true;

    // DIAGNOSTIC SB-26 — REMOVE
    debugPrint('[DIAG] onError ${request.method} ${request.path} '
        'status=${err.response?.statusCode} refreshable=$refreshable');

    if (!refreshable) {
      handler.next(err);
      return;
    }

    try {
      final String newAccess = await _singleFlightRefresh();
      debugPrint('[DIAG] refresh OK, retrying ${request.path}'); // DIAGNOSTIC — REMOVE
      final Response<dynamic> response = await _retry(request, newAccess);
      handler.resolve(response);
    } on ApiException catch (failure) {
      debugPrint('[DIAG] refresh/retry FAILED ${request.path}: $failure'); // DIAGNOSTIC — REMOVE
      await _failAuth();
      handler.reject(_unauthorized(request, failure));
    } catch (failure) {
      debugPrint('[DIAG] refresh/retry THREW ${request.path}: $failure'); // DIAGNOSTIC — REMOVE
      await _failAuth();
      handler.reject(_unauthorized(request, failure));
    }
  }

  Future<String> _singleFlightRefresh() {
    final Future<String>? existing = _inFlightRefresh;
    if (existing != null) {
      return existing;
    }
    final Future<String> started = _refresh();
    _inFlightRefresh = started;
    return started.whenComplete(() {
      _inFlightRefresh = null;
    });
  }

  Future<Response<dynamic>> _retry(
    RequestOptions request,
    String newAccess,
  ) {
    final Options options = Options(
      method: request.method,
      headers: Map<String, dynamic>.of(request.headers)
        ..[_authorizationHeader] = 'Bearer $newAccess',
      responseType: request.responseType,
      contentType: request.contentType,
      extra: Map<String, dynamic>.of(request.extra)..[_retriedFlag] = true,
    );
    return _dio.request<dynamic>(
      request.path,
      data: request.data,
      queryParameters: request.queryParameters,
      options: options,
    );
  }

  Future<void> _failAuth() async {
    await _tokenStorage.clear();
    _onAuthFailure();
  }

  DioException _unauthorized(RequestOptions request, Object failure) {
    return DioException(
      requestOptions: request,
      type: DioExceptionType.badResponse,
      error: failure is UnauthorizedException
          ? failure
          : const UnauthorizedException(),
    );
  }

  bool _isUnauthenticated(RequestOptions options) {
    final String path = options.path;
    return _unauthenticatedPaths.any(
      (String unauth) => path == unauth || path.endsWith('/$unauth'),
    );
  }
}
