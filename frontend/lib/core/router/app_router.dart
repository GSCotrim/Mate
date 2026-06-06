import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../features/auth/presentation/sign_in_screen.dart';
import '../../features/catalog/presentation/aprender_screen.dart';
import '../../features/catalog/presentation/tracks_screen.dart';
import '../../features/catalog/presentation/trilha/trilha_screen.dart';
import '../../features/lesson/presentation/celebration_screen.dart';
import '../../features/lesson/presentation/lesson_screen.dart';
import '../../features/profile/presentation/about_screen.dart';
import '../../features/profile/presentation/account_screen.dart';
import '../../features/profile/presentation/help_screen.dart';
import '../../features/profile/presentation/preferences_screen.dart';
import '../../features/shell/presentation/app_shell.dart';
import '../../features/shell/presentation/ofensiva_screen.dart';
import '../../features/shell/presentation/perfil_screen.dart';
import '../../features/shell/presentation/vestibular_screen.dart';
import '../auth/auth_controller.dart';

const String signInLocation = '/sign-in';
const String homeLocation = '/';
const String aprenderLocation = '/aprender';
const String vestibularLocation = '/vestibular';
const String ofensivaLocation = '/ofensiva';
const String perfilLocation = '/perfil';
const String accountLocation = '/perfil/conta';
const String preferencesLocation = '/perfil/preferencias';
const String helpLocation = '/perfil/ajuda';
const String aboutLocation = '/perfil/sobre';

final GlobalKey<NavigatorState> _rootNavigatorKey =
    GlobalKey<NavigatorState>(debugLabel: 'root');
final GlobalKey<NavigatorState> _aprenderNavigatorKey =
    GlobalKey<NavigatorState>(debugLabel: 'aprender');
final GlobalKey<NavigatorState> _vestibularNavigatorKey =
    GlobalKey<NavigatorState>(debugLabel: 'vestibular');
final GlobalKey<NavigatorState> _ofensivaNavigatorKey =
    GlobalKey<NavigatorState>(debugLabel: 'ofensiva');
final GlobalKey<NavigatorState> _perfilNavigatorKey =
    GlobalKey<NavigatorState>(debugLabel: 'perfil');

final Provider<GoRouter> appRouterProvider = Provider<GoRouter>((Ref ref) {
  final AuthController authController =
      ref.watch(authControllerProvider.notifier);

  return GoRouter(
    navigatorKey: _rootNavigatorKey,
    initialLocation: aprenderLocation,
    refreshListenable: authController.listenable,
    redirect: (BuildContext context, GoRouterState state) {
      final AuthState authState = ref.read(authControllerProvider);
      final bool signedIn = authState == AuthState.signedIn;
      final bool atSignIn = state.matchedLocation == signInLocation;

      if (!signedIn) {
        return atSignIn ? null : signInLocation;
      }
      if (atSignIn || state.matchedLocation == homeLocation) {
        return aprenderLocation;
      }
      return null;
    },
    routes: <RouteBase>[
      GoRoute(
        path: signInLocation,
        builder: (BuildContext context, GoRouterState state) {
          return const SignInScreen();
        },
      ),
      GoRoute(
        path: '/lessons/:id',
        parentNavigatorKey: _rootNavigatorKey,
        builder: (BuildContext context, GoRouterState state) {
          return LessonScreen(lessonId: state.pathParameters['id']!);
        },
      ),
      GoRoute(
        path: '/lessons/:id/done',
        parentNavigatorKey: _rootNavigatorKey,
        builder: (BuildContext context, GoRouterState state) {
          return CelebrationScreen(lessonId: state.pathParameters['id']!);
        },
      ),
      StatefulShellRoute.indexedStack(
        builder: (
          BuildContext context,
          GoRouterState state,
          StatefulNavigationShell navigationShell,
        ) {
          return AppShell(navigationShell: navigationShell);
        },
        branches: <StatefulShellBranch>[
          StatefulShellBranch(
            navigatorKey: _aprenderNavigatorKey,
            routes: <RouteBase>[
              GoRoute(
                path: aprenderLocation,
                builder: (BuildContext context, GoRouterState state) {
                  return const AprenderScreen();
                },
              ),
              GoRoute(
                path: '/subjects/:id/tracks',
                builder: (BuildContext context, GoRouterState state) {
                  return TracksScreen(subjectId: state.pathParameters['id']!);
                },
              ),
              GoRoute(
                path: '/tracks/:id',
                builder: (BuildContext context, GoRouterState state) {
                  return TrilhaScreen(trackId: state.pathParameters['id']!);
                },
              ),
            ],
          ),
          StatefulShellBranch(
            navigatorKey: _vestibularNavigatorKey,
            routes: <RouteBase>[
              GoRoute(
                path: vestibularLocation,
                builder: (BuildContext context, GoRouterState state) {
                  return const VestibularScreen();
                },
              ),
            ],
          ),
          StatefulShellBranch(
            navigatorKey: _ofensivaNavigatorKey,
            routes: <RouteBase>[
              GoRoute(
                path: ofensivaLocation,
                builder: (BuildContext context, GoRouterState state) {
                  return const OfensivaScreen();
                },
              ),
            ],
          ),
          StatefulShellBranch(
            navigatorKey: _perfilNavigatorKey,
            routes: <RouteBase>[
              GoRoute(
                path: perfilLocation,
                builder: (BuildContext context, GoRouterState state) {
                  return const PerfilScreen();
                },
              ),
              GoRoute(
                path: accountLocation,
                builder: (BuildContext context, GoRouterState state) {
                  return const AccountScreen();
                },
              ),
              GoRoute(
                path: preferencesLocation,
                builder: (BuildContext context, GoRouterState state) {
                  return const PreferencesScreen();
                },
              ),
              GoRoute(
                path: helpLocation,
                builder: (BuildContext context, GoRouterState state) {
                  return const HelpScreen();
                },
              ),
              GoRoute(
                path: aboutLocation,
                builder: (BuildContext context, GoRouterState state) {
                  return const AboutScreen();
                },
              ),
            ],
          ),
        ],
      ),
    ],
  );
});
