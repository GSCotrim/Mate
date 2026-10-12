import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:sentry_flutter/sentry_flutter.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'app.dart';
import 'core/auth/auth_controller.dart';
import 'core/config/demo_flag.dart';
import 'core/config/sentry_flag.dart';
import 'demo/demo_repositories.dart';
import 'features/catalog/data/catalog_repository.dart';
import 'features/lesson/data/lesson_position_repository.dart';
import 'features/lesson/data/lesson_repository.dart';
import 'features/profile/data/profile_repository.dart';
import 'features/profile/presentation/preferences_controller.dart';
import 'features/profile/presentation/profile_providers.dart';
import 'features/progress/data/progress_repository.dart';

Future<void> main() async {
  if (kSentryEnabled) {
    await SentryFlutter.init(
      (SentryFlutterOptions options) {
        options.dsn = kSentryDsn;
      },
      appRunner: _run,
    );
    return;
  }
  await _run();
}

Future<void> _run() async {
  WidgetsFlutterBinding.ensureInitialized();
  final SharedPreferences sharedPreferences =
      await SharedPreferences.getInstance();
  runApp(
    ProviderScope(
      overrides: <Override>[
        sharedPreferencesProvider.overrideWithValue(sharedPreferences),
        if (kDemo) ..._demoOverrides(),
      ],
      child: const MateApp(),
    ),
  );
}

List<Override> _demoOverrides() {
  return <Override>[
    authRepositoryProvider.overrideWith(
      (Ref ref) =>
          FakeAuthRepository(tokenStorage: ref.watch(tokenStorageProvider)),
    ),
    catalogRepositoryProvider.overrideWithValue(FakeCatalogRepository()),
    lessonRepositoryProvider.overrideWithValue(FakeLessonRepository()),
    lessonPositionRepositoryProvider
        .overrideWithValue(FakeLessonPositionRepository()),
    progressRepositoryProvider.overrideWithValue(FakeProgressRepository()),
    profileRepositoryProvider.overrideWithValue(FakeProfileRepository()),
    userDisplayNameProvider.overrideWithValue('Ana'),
    userEmailProvider.overrideWithValue('ana.souza@gmail.com'),
    userOrganizationProvider
        .overrideWithValue('Cursinho Popular de Paraisópolis'),
  ];
}
