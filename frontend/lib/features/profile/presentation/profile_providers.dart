import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../catalog/domain/subject_overview.dart';
import '../../catalog/presentation/home_providers.dart';
import '../data/profile_repository.dart';
import '../domain/user_profile.dart';
import 'profile_stats.dart';

const String fallbackDisplayName = 'Estudante';

final FutureProvider<UserProfile> userProfileProvider =
    FutureProvider<UserProfile>((Ref ref) async {
  return ref.watch(profileRepositoryProvider).fetchMe();
});

final Provider<String> userDisplayNameProvider = Provider<String>((Ref ref) {
  final AsyncValue<UserProfile> profile = ref.watch(userProfileProvider);
  return profile.maybeWhen(
    data: (UserProfile value) =>
        value.name.trim().isNotEmpty ? value.name : fallbackDisplayName,
    orElse: () => fallbackDisplayName,
  );
});

final Provider<String?> userEmailProvider = Provider<String?>((Ref ref) {
  final AsyncValue<UserProfile> profile = ref.watch(userProfileProvider);
  return profile.maybeWhen(
    data: (UserProfile value) => value.email,
    orElse: () => null,
  );
});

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
