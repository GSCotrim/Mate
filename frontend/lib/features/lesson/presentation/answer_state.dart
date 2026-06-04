import 'package:flutter/foundation.dart';

import '../domain/answer_result.dart';

enum AnswerStatus { unanswered, submitting, answered }

@immutable
class AnswerState {
  const AnswerState({
    this.status = AnswerStatus.unanswered,
    this.result,
  });

  final AnswerStatus status;
  final AnswerResult? result;

  bool get isSubmitting => status == AnswerStatus.submitting;

  bool get isAnswered => status == AnswerStatus.answered;

  bool get isCorrect => result?.correct ?? false;

  bool get isWrong => isAnswered && !isCorrect;

  bool get isLocked => isAnswered && isCorrect;

  AnswerState submitting() => const AnswerState(status: AnswerStatus.submitting);

  AnswerState resolved(AnswerResult result) =>
      AnswerState(status: AnswerStatus.answered, result: result);

  AnswerState reset() => const AnswerState();

  @override
  bool operator ==(Object other) {
    return other is AnswerState &&
        other.status == status &&
        other.result == result;
  }

  @override
  int get hashCode => Object.hash(status, result);
}
