import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../catalog/domain/subject_overview.dart';
import '../../catalog/presentation/home_providers.dart';
import 'profile_stats.dart';

final Provider<String> userDisplayNameProvider =
    Provider<String>((Ref ref) => 'Estudante');

final Provider<String?> userEmailProvider =
    Provider<String?>((Ref ref) => null);

final Provider<String?> userOrganizationProvider =
    Provider<String?>((Ref ref) => null);

final FutureProvider<ProfileStats> profileStatsProvider =
    FutureProvider<ProfileStats>((Ref ref) async {
  final List<SubjectOverview> overviews =
      await ref.watch(subjectOverviewsProvider.future);

  int completedLessons = 0;
  int activeTracks = 0;
  for (final SubjectOverview overview in overviews) {
    completedLessons += overview.completedLessons ?? 0;
    if (overview.inProgress) {
      activeTracks += 1;
    }
  }

  return ProfileStats(
    completedLessons: completedLessons,
    activeTracks: activeTracks,
  );
});
