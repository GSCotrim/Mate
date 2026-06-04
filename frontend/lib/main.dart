import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'app.dart';
import 'core/auth/auth_controller.dart';
import 'core/config/demo_flag.dart';
import 'demo/demo_repositories.dart';
import 'features/catalog/data/catalog_repository.dart';
import 'features/lesson/data/lesson_repository.dart';
import 'features/profile/presentation/profile_providers.dart';
import 'features/progress/data/progress_repository.dart';

void main() {
  runApp(
    ProviderScope(
      overrides: kDemo ? _demoOverrides() : const <Override>[],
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
    progressRepositoryProvider.overrideWithValue(FakeProgressRepository()),
    userDisplayNameProvider.overrideWithValue('Ana'),
    userEmailProvider.overrideWithValue('ana.souza@gmail.com'),
    userOrganizationProvider
        .overrideWithValue('Cursinho Popular de Paraisópolis'),
  ];
}
