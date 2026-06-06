import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/api/api_client.dart';
import 'package:mate/features/profile/data/profile_repository.dart';
import 'package:mate/features/profile/domain/user_profile.dart';
import 'package:mate/features/profile/presentation/profile_providers.dart';

class _FakeProfileRepository extends ProfileRepository {
  _FakeProfileRepository(this._future) : super(apiClient: ApiClient());

  final Future<UserProfile> _future;

  @override
  Future<UserProfile> fetchMe() => _future;

  @override
  Future<UserProfile> updateName(String name) =>
      Future<UserProfile>.value(UserProfile(name: name, email: 'x@y.com'));
}

ProviderContainer _containerFor(Future<UserProfile> future) {
  final ProviderContainer container = ProviderContainer(
    overrides: <Override>[
      profileRepositoryProvider
          .overrideWithValue(_FakeProfileRepository(future)),
    ],
  );
  addTearDown(container.dispose);
  return container;
}

void main() {
  group('userDisplayNameProvider', () {
    test('falls back to Estudante while loading', () {
      final ProviderContainer container =
          _containerFor(Completer<UserProfile>().future);

      expect(container.read(userDisplayNameProvider), 'Estudante');
    });

    test('falls back to Estudante on error', () async {
      final ProviderContainer container = _containerFor(
        Future<UserProfile>.error(Exception('boom')),
      );

      await container.read(userProfileProvider.future).catchError(
            (Object _) => const UserProfile(name: '', email: ''),
          );

      expect(container.read(userDisplayNameProvider), 'Estudante');
    });

    test('falls back to Estudante when the name is empty', () async {
      final ProviderContainer container = _containerFor(
        Future<UserProfile>.value(
          const UserProfile(name: '', email: 'dev@mate.local'),
        ),
      );

      await container.read(userProfileProvider.future);

      expect(container.read(userDisplayNameProvider), 'Estudante');
    });

    test('returns the real name when the profile loads', () async {
      final ProviderContainer container = _containerFor(
        Future<UserProfile>.value(
          const UserProfile(name: 'Dev User', email: 'dev@mate.local'),
        ),
      );

      await container.read(userProfileProvider.future);

      expect(container.read(userDisplayNameProvider), 'Dev User');
    });
  });

  group('userEmailProvider', () {
    test('is null while loading', () {
      final ProviderContainer container =
          _containerFor(Completer<UserProfile>().future);

      expect(container.read(userEmailProvider), isNull);
    });

    test('returns the email when the profile loads', () async {
      final ProviderContainer container = _containerFor(
        Future<UserProfile>.value(
          const UserProfile(name: 'Dev User', email: 'dev@mate.local'),
        ),
      );

      await container.read(userProfileProvider.future);

      expect(container.read(userEmailProvider), 'dev@mate.local');
    });
  });
}
