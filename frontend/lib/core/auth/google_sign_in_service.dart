import 'package:flutter/services.dart';
import 'package:flutter_appauth/flutter_appauth.dart';

import 'platform_target.dart';

class GoogleAuthorization {
  const GoogleAuthorization({required this.code, required this.codeVerifier});

  final String code;
  final String codeVerifier;
}

class GoogleSignInException implements Exception {
  const GoogleSignInException(this.message);

  final String message;

  @override
  String toString() => 'GoogleSignInException: $message';
}

abstract interface class GoogleSignInService {
  Future<GoogleAuthorization?> authorize();
}

class AppAuthGoogleSignInService implements GoogleSignInService {
  AppAuthGoogleSignInService({
    required String clientId,
    required String redirectUri,
    FlutterAppAuth? appAuth,
    String issuer = 'https://accounts.google.com',
    List<String> scopes = const <String>['openid', 'email', 'profile'],
  })  : _clientId = clientId,
        _redirectUri = redirectUri,
        _issuer = issuer,
        _scopes = scopes,
        _appAuth = appAuth ?? const FlutterAppAuth();

  factory AppAuthGoogleSignInService.fromEnvironment() {
    final bool isIos = currentPlatformName() == 'IOS';
    final String clientId = isIos
        ? const String.fromEnvironment('GOOGLE_IOS_CLIENT_ID')
        : const String.fromEnvironment('GOOGLE_ANDROID_CLIENT_ID');
    final String redirectUri = isIos
        ? const String.fromEnvironment('GOOGLE_IOS_REDIRECT_URI')
        : const String.fromEnvironment('GOOGLE_ANDROID_REDIRECT_URI');
    return AppAuthGoogleSignInService(
      clientId: clientId,
      redirectUri: redirectUri,
    );
  }

  final String _clientId;
  final String _redirectUri;
  final String _issuer;
  final List<String> _scopes;
  final FlutterAppAuth _appAuth;

  @override
  Future<GoogleAuthorization?> authorize() async {
    try {
      final AuthorizationResponse response = await _appAuth.authorize(
        AuthorizationRequest(
          _clientId,
          _redirectUri,
          issuer: _issuer,
          scopes: _scopes,
        ),
      );
      final String? code = response.authorizationCode;
      final String? codeVerifier = response.codeVerifier;
      if (code == null || codeVerifier == null) {
        return null;
      }
      return GoogleAuthorization(code: code, codeVerifier: codeVerifier);
    } on FlutterAppAuthUserCancelledException {
      return null;
    } on PlatformException catch (error) {
      throw GoogleSignInException(error.message ?? error.code);
    }
  }
}
