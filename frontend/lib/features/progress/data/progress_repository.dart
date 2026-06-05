import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_client.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/auth/auth_controller.dart';
import '../domain/streak.dart';

class ProgressRepository {
  ProgressRepository({required ApiClient apiClient}) : _apiClient = apiClient;

  static const String _streakPath = 'me/streak';

  final ApiClient _apiClient;

  Future<Streak?> fetchStreak() async {
    try {
      final dynamic body = await _apiClient.get(_streakPath);
      return Streak.fromJson(body as Map<String, dynamic>);
    } on NotFoundException {
      return null;
    }
  }
}

final Provider<ProgressRepository> progressRepositoryProvider =
    Provider<ProgressRepository>((Ref ref) {
  return ProgressRepository(apiClient: ref.watch(apiClientProvider));
});
