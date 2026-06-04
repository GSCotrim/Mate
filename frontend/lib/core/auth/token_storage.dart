import 'package:flutter_secure_storage/flutter_secure_storage.dart';

class TokenStorage {
  TokenStorage({FlutterSecureStorage? secureStorage})
      : _secureStorage = secureStorage ?? _defaultStorage();

  static const String _accessKey = 'mate.accessToken';
  static const String _refreshKey = 'mate.refreshToken';

  final FlutterSecureStorage _secureStorage;

  static FlutterSecureStorage _defaultStorage() {
    return const FlutterSecureStorage();
  }

  Future<String?> readAccess() => _secureStorage.read(key: _accessKey);

  Future<String?> readRefresh() => _secureStorage.read(key: _refreshKey);

  Future<void> write({required String access, required String refresh}) async {
    await _secureStorage.write(key: _accessKey, value: access);
    await _secureStorage.write(key: _refreshKey, value: refresh);
  }

  Future<void> clear() async {
    await _secureStorage.delete(key: _accessKey);
    await _secureStorage.delete(key: _refreshKey);
  }
}
