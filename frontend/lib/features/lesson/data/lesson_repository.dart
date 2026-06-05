import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_client.dart';
import '../../../core/auth/auth_controller.dart';
import '../domain/answer_result.dart';
import '../domain/full_lesson.dart';

class LessonRepository {
  LessonRepository({required ApiClient apiClient}) : _apiClient = apiClient;

  static const String _lessonsPath = 'lessons';
  static const String _exercisesPath = 'exercises';
  static const String _optionIdKey = 'optionId';
  static const String _answerKey = 'answer';

  final ApiClient _apiClient;

  Future<FullLesson> fetchLesson(String id) async {
    final dynamic body = await _apiClient.get('$_lessonsPath/$id');
    return FullLesson.fromJson(body as Map<String, dynamic>);
  }

  Future<AnswerResult> submitAnswer(
    String exerciseId, {
    String? optionId,
    String? answer,
  }) async {
    final Map<String, dynamic> requestBody = optionId != null
        ? <String, dynamic>{_optionIdKey: optionId}
        : <String, dynamic>{_answerKey: answer};
    final dynamic body = await _apiClient.post(
      '$_exercisesPath/$exerciseId/answer',
      body: requestBody,
    );
    return AnswerResult.fromJson(body as Map<String, dynamic>);
  }

  Future<void> completeLesson(String id) async {
    await _apiClient.post('$_lessonsPath/$id/complete');
  }
}

final Provider<LessonRepository> lessonRepositoryProvider =
    Provider<LessonRepository>((Ref ref) {
  return LessonRepository(apiClient: ref.watch(apiClientProvider));
});
