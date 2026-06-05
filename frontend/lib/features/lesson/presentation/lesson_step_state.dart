import 'package:flutter/foundation.dart';

@immutable
class LessonStepState {
  const LessonStepState({
    this.currentIndex = 0,
    this.furthestUnlocked = 0,
  });

  final int currentIndex;
  final int furthestUnlocked;

  bool isUnlocked(int index) => index <= furthestUnlocked;

  LessonStepState copyWith({
    int? currentIndex,
    int? furthestUnlocked,
  }) {
    return LessonStepState(
      currentIndex: currentIndex ?? this.currentIndex,
      furthestUnlocked: furthestUnlocked ?? this.furthestUnlocked,
    );
  }

  @override
  bool operator ==(Object other) {
    return other is LessonStepState &&
        other.currentIndex == currentIndex &&
        other.furthestUnlocked == furthestUnlocked;
  }

  @override
  int get hashCode => Object.hash(currentIndex, furthestUnlocked);
}
