import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_client.dart';
import '../../../core/auth/auth_controller.dart';
import '../domain/user_profile.dart';

class ProfileRepository {
  ProfileRepository({required ApiClient apiClient}) : _apiClient = apiClient;

  static const String _profilePath = 'users/me';

  final ApiClient _apiClient;

  Future<UserProfile> fetchMe() async {
    final dynamic body = await _apiClient.get(_profilePath);
    return UserProfile.fromJson(body as Map<String, dynamic>);
  }

  Future<UserProfile> updateName(String name) async {
    final dynamic body = await _apiClient.patch(
      _profilePath,
      body: <String, dynamic>{'name': name},
    );
    return UserProfile.fromJson(body as Map<String, dynamic>);
  }
}

final Provider<ProfileRepository> profileRepositoryProvider =
    Provider<ProfileRepository>((Ref ref) {
  return ProfileRepository(apiClient: ref.watch(apiClientProvider));
});
