import 'package:flutter_secure_storage/flutter_secure_storage.dart';

class TokenStorage {
  TokenStorage({FlutterSecureStorage? secureStorage})
      : _secureStorage = secureStorage ?? _defaultStorage();

  static const String _accessKey = 'mate.accessToken';
  static const String _refreshKey = 'mate.refreshToken';

  final FlutterSecureStorage _secureStorage;

  String? _cachedAccess;
  String? _cachedRefresh;

  static FlutterSecureStorage _defaultStorage() {
    return const FlutterSecureStorage();
  }

  Future<String?> readAccess() async {
    final String? cached = _cachedAccess;
    if (cached != null) {
      return cached;
    }
    final String? stored = await _secureStorage.read(key: _accessKey);
    _cachedAccess = stored;
    return stored;
  }

  Future<String?> readRefresh() async {
    final String? cached = _cachedRefresh;
    if (cached != null) {
      return cached;
    }
    final String? stored = await _secureStorage.read(key: _refreshKey);
    _cachedRefresh = stored;
    return stored;
  }

  Future<void> write({required String access, required String refresh}) async {
    _cachedAccess = access;
    _cachedRefresh = refresh;
    await _secureStorage.write(key: _accessKey, value: access);
    await _secureStorage.write(key: _refreshKey, value: refresh);
  }

  Future<void> clear() async {
    _cachedAccess = null;
    _cachedRefresh = null;
    await _secureStorage.delete(key: _accessKey);
    await _secureStorage.delete(key: _refreshKey);
  }
}
