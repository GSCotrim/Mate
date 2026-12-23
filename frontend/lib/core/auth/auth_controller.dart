import 'package:dio/dio.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../api/api_client.dart';
import 'auth_interceptor.dart';
import 'auth_repository.dart';
import 'google_sign_in_service.dart';
import 'token_storage.dart';

enum AuthState { signedOut, signedIn }

final Provider<TokenStorage> tokenStorageProvider = Provider<TokenStorage>(
  (Ref ref) => TokenStorage(),
);

final Provider<ApiClient> apiClientProvider = Provider<ApiClient>((Ref ref) {
  final TokenStorage tokenStorage = ref.watch(tokenStorageProvider);
  final Dio dio = Dio();
  final ApiClient apiClient = ApiClient(dio: dio);
  dio.interceptors.add(
    AuthInterceptor(
      dio: dio,
      tokenStorage: tokenStorage,
      refresh: () => ref.read(authRepositoryProvider).refresh(),
      onAuthFailure: () =>
          ref.read(authControllerProvider.notifier).onAuthFailure(),
    ),
  );
  return apiClient;
});

final Provider<ApiClient> unauthenticatedApiClientProvider =
    Provider<ApiClient>((Ref ref) => ApiClient());

final Provider<GoogleSignInService> googleSignInServiceProvider =
    Provider<GoogleSignInService>(
  (Ref ref) => NativeGoogleSignInService.fromEnvironment(),
);

final Provider<AuthRepository> authRepositoryProvider =
    Provider<AuthRepository>((Ref ref) {
  return AuthRepository(
    apiClient: ref.watch(unauthenticatedApiClientProvider),
    tokenStorage: ref.watch(tokenStorageProvider),
    googleSignInService: ref.watch(googleSignInServiceProvider),
  );
});

final NotifierProvider<AuthController, AuthState> authControllerProvider =
    NotifierProvider<AuthController, AuthState>(AuthController.new);

class _AuthListenable extends ChangeNotifier {
  void notify() => notifyListeners();
}

class AuthController extends Notifier<AuthState> {
  final _AuthListenable _listenable = _AuthListenable();

  Listenable get listenable => _listenable;

  @override
  AuthState build() {
    ref.onDispose(_listenable.dispose);
    return AuthState.signedOut;
  }

  Future<void> init() async {
    final String? access = await ref.read(tokenStorageProvider).readAccess();
    _set(
      access != null && access.isNotEmpty
          ? AuthState.signedIn
          : AuthState.signedOut,
    );
  }

  Future<void> signInDev() async {
    await ref.read(authRepositoryProvider).devSignIn();
    _set(AuthState.signedIn);
  }

  Future<bool> signInWithGoogle() async {
    final bool signedIn =
        await ref.read(authRepositoryProvider).signInWithGoogle();
    if (signedIn) {
      _set(AuthState.signedIn);
    }
    return signedIn;
  }

  Future<void> signOut() async {
    await ref.read(authRepositoryProvider).signOut();
    _set(AuthState.signedOut);
  }

  void onAuthFailure() {
    _set(AuthState.signedOut);
  }

  void _set(AuthState next) {
    if (state == next) {
      return;
    }
    state = next;
    _listenable.notify();
  }
}
