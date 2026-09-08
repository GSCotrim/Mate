import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/lesson/presentation/lesson_providers.dart';
import 'package:mate/features/lesson/presentation/lesson_step_state.dart';

const String _lessonId = 'l1';

ProviderContainer _container() {
  final ProviderContainer container = ProviderContainer();
  addTearDown(container.dispose);
  return container;
}

void main() {
  group('LessonStepController.resumeTo', () {
    test('does not drag currentIndex backward once advanced', () {
      final ProviderContainer container = _container();
      final LessonStepController controller = container
          .read(lessonStepControllerProvider(_lessonId).notifier);

      controller.unlockAndAdvance();
      controller.unlockAndAdvance();
      controller.unlockAndAdvance();

      LessonStepState state =
          container.read(lessonStepControllerProvider(_lessonId));
      expect(state.currentIndex, 3);
      expect(state.furthestUnlocked, 3);

      controller.resumeTo(2);

      state = container.read(lessonStepControllerProvider(_lessonId));
      expect(state.currentIndex, 3);
      expect(state.furthestUnlocked, 3);
    });

    test('still moves forward past the current index', () {
      final ProviderContainer container = _container();
      final LessonStepController controller = container
          .read(lessonStepControllerProvider(_lessonId).notifier);

      controller.unlockAndAdvance();
      controller.unlockAndAdvance();
      controller.unlockAndAdvance();

      controller.resumeTo(5);

      final LessonStepState state =
          container.read(lessonStepControllerProvider(_lessonId));
      expect(state.currentIndex, 5);
      expect(state.furthestUnlocked, 5);
    });

    test('resumes forward from a fresh controller', () {
      final ProviderContainer container = _container();
      final LessonStepController controller = container
          .read(lessonStepControllerProvider(_lessonId).notifier);

      controller.resumeTo(2);

      final LessonStepState state =
          container.read(lessonStepControllerProvider(_lessonId));
      expect(state.currentIndex, 2);
      expect(state.furthestUnlocked, 2);
    });
  });
}
