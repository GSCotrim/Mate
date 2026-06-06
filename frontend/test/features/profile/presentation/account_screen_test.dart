import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_client.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/profile/data/profile_repository.dart';
import 'package:mate/features/profile/domain/user_profile.dart';
import 'package:mate/features/profile/presentation/account_screen.dart';
import 'package:mate/features/profile/presentation/profile_providers.dart';

class _RecordingProfileRepository extends ProfileRepository {
  _RecordingProfileRepository({this.shouldFail = false})
      : super(apiClient: ApiClient());

  final bool shouldFail;
  final List<String> savedNames = <String>[];

  @override
  Future<UserProfile> fetchMe() async {
    return const UserProfile(name: 'Dev User', email: 'dev@mate.local');
  }

  @override
  Future<UserProfile> updateName(String name) async {
    if (shouldFail) {
      throw Exception('save failed');
    }
    savedNames.add(name);
    return UserProfile(name: name, email: 'dev@mate.local');
  }
}

Widget _pump({
  required ProfileRepository repository,
  required String displayName,
}) {
  return ProviderScope(
    overrides: <Override>[
      profileRepositoryProvider.overrideWithValue(repository),
      userDisplayNameProvider.overrideWithValue(displayName),
      userEmailProvider.overrideWithValue('dev@mate.local'),
      userOrganizationProvider.overrideWithValue(null),
    ],
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const AccountScreen(),
    ),
  );
}

void main() {
  testWidgets('shows the current name and a read-only email',
      (WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    await tester.pumpWidget(
      _pump(
        repository: _RecordingProfileRepository(),
        displayName: 'Dev User',
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('account-name-field')), findsOneWidget);
    expect(find.text('Dev User'), findsOneWidget);
    expect(find.text('dev@mate.local'), findsOneWidget);
  });

  testWidgets('shows the placeholder hint when the name is empty',
      (WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    await tester.pumpWidget(
      _pump(
        repository: _RecordingProfileRepository(),
        displayName: 'Estudante',
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Adicione seu nome'), findsOneWidget);
  });

  testWidgets('editing the name and saving calls the repository',
      (WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    final _RecordingProfileRepository repository =
        _RecordingProfileRepository();

    await tester.pumpWidget(
      _pump(repository: repository, displayName: 'Dev User'),
    );
    await tester.pumpAndSettle();

    await tester.enterText(
      find.byKey(const Key('account-name-field')),
      'New Name',
    );
    await tester.pump();

    await tester.tap(find.byKey(const Key('account-name-save')));
    await tester.pumpAndSettle();

    expect(repository.savedNames, <String>['New Name']);
  });

  testWidgets('shows an error message when saving fails',
      (WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    await tester.pumpWidget(
      _pump(
        repository: _RecordingProfileRepository(shouldFail: true),
        displayName: 'Dev User',
      ),
    );
    await tester.pumpAndSettle();

    await tester.enterText(
      find.byKey(const Key('account-name-field')),
      'New Name',
    );
    await tester.pump();

    await tester.tap(find.byKey(const Key('account-name-save')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('account-name-error')), findsOneWidget);
  });
}
