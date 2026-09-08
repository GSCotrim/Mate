import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_client.dart';
import '../../../core/auth/auth_controller.dart';
import '../domain/lesson_position.dart';

class LessonPositionRepository {
  LessonPositionRepository({required ApiClient apiClient})
      : _apiClient = apiClient;

  static const String _lessonsPath = 'lessons';
  static const String _positionPath = 'position';
  static const String _blockIdKey = 'blockId';

  final ApiClient _apiClient;

  Future<LessonPosition> fetchPosition(String lessonId) async {
    final dynamic body =
        await _apiClient.get('$_lessonsPath/$lessonId/$_positionPath');
    return LessonPosition.fromJson(body as Map<String, dynamic>);
  }

  Future<void> reportReached(String lessonId, String blockId) async {
    await _apiClient.put(
      '$_lessonsPath/$lessonId/$_positionPath',
      body: <String, dynamic>{_blockIdKey: blockId},
    );
  }
}

final Provider<LessonPositionRepository> lessonPositionRepositoryProvider =
    Provider<LessonPositionRepository>((Ref ref) {
  return LessonPositionRepository(apiClient: ref.watch(apiClientProvider));
});
