import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/lesson_position_repository.dart';
import '../data/lesson_repository.dart';
import '../domain/answer_result.dart';
import '../domain/full_lesson.dart';
import '../domain/lesson_position.dart';
import 'answer_state.dart';
import 'lesson_step_state.dart';

final FutureProviderFamily<FullLesson, String> lessonProvider =
    FutureProvider.family<FullLesson, String>((Ref ref, String id) {
  return ref.watch(lessonRepositoryProvider).fetchLesson(id);
});

final FutureProviderFamily<LessonPosition, String> lessonPositionProvider =
    FutureProvider.family<LessonPosition, String>((Ref ref, String id) {
  return ref.watch(lessonPositionRepositoryProvider).fetchPosition(id);
});

class AnswerController extends FamilyNotifier<AnswerState, String> {
  @override
  AnswerState build(String arg) => const AnswerState();

  Future<void> submitMultipleChoice(String optionId) {
    return _submit(() {
      return ref
          .read(lessonRepositoryProvider)
          .submitAnswer(arg, optionId: optionId);
    });
  }

  Future<void> submitWritten(String answer) {
    return _submit(() {
      return ref
          .read(lessonRepositoryProvider)
          .submitAnswer(arg, answer: answer);
    });
  }

  void retry() {
    state = state.reset();
  }

  Future<void> _submit(Future<AnswerResult> Function() request) async {
    if (state.isSubmitting || state.isLocked) {
      return;
    }
    state = state.submitting();
    try {
      final AnswerResult result = await request();
      state = state.resolved(result);
    } catch (_) {
      state = state.reset();
      rethrow;
    }
  }
}

final NotifierProviderFamily<AnswerController, AnswerState, String>
    answerControllerProvider =
    NotifierProvider.family<AnswerController, AnswerState, String>(
  AnswerController.new,
);

class LessonStepController extends FamilyNotifier<LessonStepState, String> {
  @override
  LessonStepState build(String arg) => const LessonStepState();

  void goTo(int index) {
    if (index < 0 || index > state.furthestUnlocked) {
      return;
    }
    state = state.copyWith(currentIndex: index);
  }

  void back() {
    if (state.currentIndex == 0) {
      return;
    }
    state = state.copyWith(currentIndex: state.currentIndex - 1);
  }

  void unlockAndAdvance() {
    final int next = state.currentIndex + 1;
    state = state.copyWith(
      currentIndex: next,
      furthestUnlocked:
          next > state.furthestUnlocked ? next : state.furthestUnlocked,
    );
  }

  void resumeTo(int index) {
    if (index <= state.currentIndex) {
      return;
    }
    state = state.copyWith(
      currentIndex: index,
      furthestUnlocked:
          index > state.furthestUnlocked ? index : state.furthestUnlocked,
    );
  }
}

final NotifierProviderFamily<LessonStepController, LessonStepState, String>
    lessonStepControllerProvider =
    NotifierProvider.family<LessonStepController, LessonStepState, String>(
  LessonStepController.new,
);
