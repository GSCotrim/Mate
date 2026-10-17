import 'package:flutter/foundation.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/catalog_repository.dart';
import '../domain/home_overview.dart';
import '../domain/resume_target.dart';
import '../domain/subject_overview.dart';
import '../domain/track.dart';
import '../domain/track_overview.dart';
import '../domain/track_progress.dart';
import 'catalog_providers.dart';

final FutureProvider<HomeOverview> homeOverviewProvider =
    FutureProvider<HomeOverview>((Ref ref) async {
  debugPrint('[DIAG] homeOverview FETCH'); // DIAGNOSTIC SB-28 — REMOVE
  final HomeOverview overview =
      await ref.watch(catalogRepositoryProvider).fetchHomeOverview();
  debugPrint('[DIAG] homeOverview resumeTarget=' // DIAGNOSTIC SB-28 — REMOVE
      '${overview.resumeTarget?.lessonId} "${overview.resumeTarget?.lessonTitle}"');
  return overview;
});

final FutureProvider<List<SubjectOverview>> subjectOverviewsProvider =
    FutureProvider<List<SubjectOverview>>((Ref ref) async {
  final HomeOverview homeOverview =
      await ref.watch(homeOverviewProvider.future);
  return homeOverview.subjects;
});

final FutureProvider<ResumeTarget?> resumeTargetProvider =
    FutureProvider<ResumeTarget?>((Ref ref) async {
  final HomeOverview homeOverview =
      await ref.watch(homeOverviewProvider.future);
  return homeOverview.resumeTarget;
});

final FutureProviderFamily<List<TrackOverview>, String> tracksOverviewProvider =
    FutureProvider.family<List<TrackOverview>, String>(
        (Ref ref, String subjectId) async {
  final List<Track> tracks =
      await ref.watch(tracksProvider(subjectId).future);

  final List<TrackOverview> overviews = <TrackOverview>[];
  for (final Track track in tracks) {
    final TrackProgress progress =
        await ref.watch(trackProgressProvider(track.id).future);
    overviews.add(
      TrackOverview(
        track: track,
        completedLessons: progress.completedLessons,
        totalLessons: progress.totalLessons,
      ),
    );
  }
  return overviews;
});
