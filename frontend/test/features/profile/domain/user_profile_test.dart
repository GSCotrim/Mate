import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/profile/domain/user_profile.dart';

void main() {
  group('UserProfile.fromJson', () {
    test('parses the name and email', () {
      final UserProfile profile = UserProfile.fromJson(const <String, dynamic>{
        'name': 'Dev User',
        'email': 'dev@mate.local',
      });

      expect(profile.name, 'Dev User');
      expect(profile.email, 'dev@mate.local');
    });

    test('parses an empty name', () {
      final UserProfile profile = UserProfile.fromJson(const <String, dynamic>{
        'name': '',
        'email': 'dev@mate.local',
      });

      expect(profile.name, '');
      expect(profile.email, 'dev@mate.local');
    });

    test('values with the same fields are equal', () {
      const UserProfile first = UserProfile(name: 'Ana', email: 'a@b.com');
      const UserProfile second = UserProfile(name: 'Ana', email: 'a@b.com');

      expect(first, second);
      expect(first.hashCode, second.hashCode);
    });
  });
}
