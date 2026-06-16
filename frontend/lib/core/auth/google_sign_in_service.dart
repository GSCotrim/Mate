import 'package:google_sign_in/google_sign_in.dart' as gsi
    show
        GoogleSignIn,
        GoogleSignInAccount,
        GoogleSignInException,
        GoogleSignInExceptionCode;

class GoogleIdentity {
  const GoogleIdentity({required this.idToken});
  final String idToken;
}

class GoogleSignInException implements Exception {
  const GoogleSignInException(this.message);
  final String message;

  @override
  String toString() => 'GoogleSignInException: $message';
}

abstract interface class GoogleSignInService {
  Future<GoogleIdentity?> signIn();
}

class NativeGoogleSignInService implements GoogleSignInService {
  NativeGoogleSignInService({
    Future<void> Function()? ensureInitialized,
    Future<String?> Function()? authenticate,
  }) : _ensureInitialized = ensureInitialized ?? _defaultEnsureInitialized,
       _authenticate = authenticate ?? _defaultAuthenticate;

  factory NativeGoogleSignInService.fromEnvironment() {
    return NativeGoogleSignInService();
  }

  final Future<void> Function() _ensureInitialized;
  final Future<String?> Function() _authenticate;

  static bool _initialized = false;

  static Future<void> _defaultEnsureInitialized() async {
    if (_initialized) {
      return;
    }
    await gsi.GoogleSignIn.instance.initialize(
      serverClientId: const String.fromEnvironment('GOOGLE_SERVER_CLIENT_ID'),
    );
    _initialized = true;
  }

  static Future<String?> _defaultAuthenticate() async {
    final gsi.GoogleSignInAccount account =
        await gsi.GoogleSignIn.instance.authenticate();
    return account.authentication.idToken;
  }

  @override
  Future<GoogleIdentity?> signIn() async {
    try {
      await _ensureInitialized();
      final String? idToken = await _authenticate();
      if (idToken == null) {
        throw const GoogleSignInException(
          'Google returned no ID token; verify GOOGLE_SERVER_CLIENT_ID is set to the Web client ID',
        );
      }
      return GoogleIdentity(idToken: idToken);
    } on gsi.GoogleSignInException catch (e) {
      if (e.code == gsi.GoogleSignInExceptionCode.canceled) {
        return null;
      }
      throw GoogleSignInException(e.description ?? e.code.toString());
    } catch (e) {
      throw GoogleSignInException(e.toString());
    }
  }
}
