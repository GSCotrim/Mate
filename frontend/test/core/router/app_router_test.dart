import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:mate/core/auth/auth_controller.dart';
import 'package:mate/core/auth/auth_repository.dart';
import 'package:mate/core/auth/token_storage.dart';
import 'package:mate/core/router/app_router.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/data/catalog_repository.dart';
import 'package:mate/features/catalog/domain/home_overview.dart';
import 'package:mate/features/catalog/domain/subject.dart';
import 'package:mate/features/catalog/domain/subject_overview.dart';
import 'package:mate/features/catalog/presentation/home_providers.dart';
import 'package:mate/features/progress/presentation/streak_providers.dart';
import 'package:mocktail/mocktail.dart';

class _MockAuthRepository extends Mock implements AuthRepository {}

class _MockTokenStorage extends Mock implements TokenStorage {}

class _MockCatalogRepository extends Mock implements CatalogRepository {}

Widget _appUnder(ProviderContainer container) {
  final GoRouter router = container.read(appRouterProvider);
  return UncontrolledProviderScope(
    container: container,
    child: MaterialApp.router(
      theme: buildMateTheme(),
      routerConfig: router,
    ),
  );
}

const HomeOverview _homeOverview = HomeOverview(
  subjects: <SubjectOverview>[
    SubjectOverview(
      subject: Subject(id: 's1', name: 'Química'),
      trackCount: 1,
    ),
  ],
);

void main() {
  late _MockAuthRepository repository;
  late _MockTokenStorage tokenStorage;
  late _MockCatalogRepository catalogRepository;

  ProviderContainer makeContainer() {
    final ProviderContainer container = ProviderContainer(
      overrides: <Override>[
        authRepositoryProvider.overrideWithValue(repository),
        tokenStorageProvider.overrideWithValue(tokenStorage),
        catalogRepositoryProvider.overrideWithValue(catalogRepository),
        streakProvider.overrideWith((Ref ref) async => null),
        homeOverviewProvider.overrideWith((Ref ref) async => _homeOverview),
      ],
    );
    addTearDown(container.dispose);
    return container;
  }

  setUp(() {
    repository = _MockAuthRepository();
    tokenStorage = _MockTokenStorage();
    catalogRepository = _MockCatalogRepository();
    when(() => catalogRepository.fetchSubjects()).thenAnswer(
      (_) async => const <Subject>[
        Subject(id: 's1', name: 'Química'),
      ],
    );
  });

  testWidgets('unauthenticated lands on the sign-in screen',
      (WidgetTester tester) async {
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => null);
    final ProviderContainer container = makeContainer();
    await container.read(authControllerProvider.notifier).init();

    await tester.pumpWidget(_appUnder(container));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('sign-in-google-button')), findsOneWidget);
  });

  testWidgets('tapping continue signs in and routes home',
      (WidgetTester tester) async {
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => null);
    when(() => repository.signInWithGoogle()).thenAnswer((_) async => true);
    final ProviderContainer container = makeContainer();
    await container.read(authControllerProvider.notifier).init();

    await tester.pumpWidget(_appUnder(container));
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('sign-in-google-button')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('subjects-list')), findsOneWidget);
  });

  testWidgets('authenticated start lands on the home screen',
      (WidgetTester tester) async {
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => 'access');
    final ProviderContainer container = makeContainer();
    await container.read(authControllerProvider.notifier).init();

    await tester.pumpWidget(_appUnder(container));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('subjects-list')), findsOneWidget);
  });

  testWidgets('the bottom-nav shell exposes all four tabs',
      (WidgetTester tester) async {
    when(() => tokenStorage.readAccess()).thenAnswer((_) async => 'access');
    final ProviderContainer container = makeContainer();
    await container.read(authControllerProvider.notifier).init();

    await tester.pumpWidget(_appUnder(container));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('nav-tab-aprender')), findsOneWidget);
    expect(find.byKey(const Key('nav-tab-vestibular')), findsOneWidget);
    expect(find.byKey(const Key('nav-tab-ofensiva')), findsOneWidget);
    expect(find.byKey(const Key('nav-tab-perfil')), findsOneWidget);
  });

  testWidgets('tapping sign-out from the profile tab routes to sign-in',
      (WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    when(() => tokenStorage.readAccess()).thenAnswer((_) async => 'access');
    when(() => repository.signOut()).thenAnswer((_) async {});
    final ProviderContainer container = makeContainer();
    await container.read(authControllerProvider.notifier).init();

    await tester.pumpWidget(_appUnder(container));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('subjects-list')), findsOneWidget);

    await tester.tap(find.byKey(const Key('nav-tab-perfil')));
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('sign-out-button')));
    await tester.pumpAndSettle();

    verify(() => repository.signOut()).called(1);
    expect(find.byKey(const Key('sign-in-google-button')), findsOneWidget);
    expect(find.byKey(const Key('subjects-list')), findsNothing);
  });
}
