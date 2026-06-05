import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/auth/auth_controller.dart';
import 'package:mate/core/auth/auth_repository.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mocktail/mocktail.dart';

class _MockAuthRepository extends Mock implements AuthRepository {}

class _MockTokenStorage extends Mock implements TokenStorage {}

void main() {
  late _MockAuthRepository repository;
  late _MockTokenStorage tokenStorage;

  ProviderContainer makeContainer() {
    final ProviderContainer container = ProviderContainer(
      overrides: <Override>[
        authRepositoryProvider.overrideWithValue(repository),
        tokenStorageProvider.overrideWithValue(tokenStorage),
      ],
    );
    addTearDown(container.dispose);
    return container;
  }

  setUp(() {
    repository = _MockAuthRepository();
    tokenStorage = _MockTokenStorage();
  });

  test('starts signedOut when there is no stored access token', () async {
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => null);
    final ProviderContainer container = makeContainer();

    await container.read(authControllerProvider.notifier).init();

    expect(container.read(authControllerProvider), AuthState.signedOut);
  });

  test('starts signedIn when a stored access token exists', () async {
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => 'access');
    final ProviderContainer container = makeContainer();

    await container.read(authControllerProvider.notifier).init();

    expect(container.read(authControllerProvider), AuthState.signedIn);
  });

  test('signInDev delegates to the repository and flips to signedIn',
      () async {
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => null);
    when(() => repository.devSignIn()).thenAnswer((_) async {});
    final ProviderContainer container = makeContainer();
    await container.read(authControllerProvider.notifier).init();

    await container.read(authControllerProvider.notifier).signInDev();

    verify(() => repository.devSignIn()).called(1);
    expect(container.read(authControllerProvider), AuthState.signedIn);
  });

  test('signOut delegates to the repository and flips to signedOut', () async {
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => 'access');
    when(() => repository.signOut()).thenAnswer((_) async {});
    final ProviderContainer container = makeContainer();
    await container.read(authControllerProvider.notifier).init();

    await container.read(authControllerProvider.notifier).signOut();

    verify(() => repository.signOut()).called(1);
    expect(container.read(authControllerProvider), AuthState.signedOut);
  });

  test('listenable notifies on state change', () async {
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => null);
    when(() => repository.devSignIn()).thenAnswer((_) async {});
    final ProviderContainer container = makeContainer();
    final AuthController controller =
        container.read(authControllerProvider.notifier);
    await controller.init();
    int notifications = 0;
    controller.listenable.addListener(() => notifications++);

    await controller.signInDev();

    expect(notifications, greaterThanOrEqualTo(1));
  });
}
