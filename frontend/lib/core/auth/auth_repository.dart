import '../api/api_client.dart';
import '../api/api_exception.dart';
import 'google_sign_in_service.dart';
import 'token_storage.dart';

class AuthRepository {
  AuthRepository({
    required ApiClient apiClient,
    required TokenStorage tokenStorage,
    required GoogleSignInService googleSignInService,
  })  : _apiClient = apiClient,
        _tokenStorage = tokenStorage,
        _googleSignInService = googleSignInService;

  static const String _devLoginPath = 'dev/login';
  static const String _refreshPath = 'users/refresh';
  static const String _logoutPath = 'users/logout';
  static const String _googlePath = 'users/oauth/google';
  static const String _accessTokenKey = 'accessToken';
  static const String _refreshTokenKey = 'refreshToken';

  final ApiClient _apiClient;
  final TokenStorage _tokenStorage;
  final GoogleSignInService _googleSignInService;

  Future<void> devSignIn() async {
    final dynamic body = await _apiClient.post(_devLoginPath);
    await _store(body);
  }

  Future<String> refresh() async {
    final String? refreshToken = await _tokenStorage.readRefresh();
    if (refreshToken == null || refreshToken.isEmpty) {
      throw const UnauthorizedException();
    }
    final dynamic body = await _apiClient.post(
      _refreshPath,
      body: <String, dynamic>{_refreshTokenKey: refreshToken},
    );
    return _store(body);
  }

  Future<void> signOut() async {
    final String? refreshToken = await _tokenStorage.readRefresh();
    if (refreshToken != null && refreshToken.isNotEmpty) {
      try {
        await _apiClient.post(
          _logoutPath,
          body: <String, dynamic>{_refreshTokenKey: refreshToken},
        );
      } on ApiException {
        await _tokenStorage.clear();
        return;
      }
    }
    await _tokenStorage.clear();
  }

  Future<bool> signInWithGoogle() async {
    final GoogleIdentity? identity = await _googleSignInService.signIn();
    if (identity == null) {
      return false;
    }
    final dynamic body = await _apiClient.post(
      _googlePath,
      body: <String, dynamic>{'idToken': identity.idToken},
    );
    await _store(body);
    return true;
  }

  Future<String> _store(dynamic body) async {
    final Map<String, dynamic> json = body as Map<String, dynamic>;
    final String access = json[_accessTokenKey] as String;
    final String refresh = json[_refreshTokenKey] as String;
    await _tokenStorage.write(access: access, refresh: refresh);
    return access;
  }
}
