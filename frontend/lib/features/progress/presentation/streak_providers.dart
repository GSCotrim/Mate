import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/progress_repository.dart';
import '../domain/streak.dart';

final FutureProvider<Streak?> streakProvider =
    FutureProvider<Streak?>((Ref ref) {
  return ref.watch(progressRepositoryProvider).fetchStreak();
});
