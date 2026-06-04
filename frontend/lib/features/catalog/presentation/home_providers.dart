import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../domain/resume_target.dart';
import '../domain/subject.dart';
import '../domain/subject_overview.dart';
import '../domain/track.dart';
import '../domain/track_detail.dart';
import '../domain/track_overview.dart';
import '../domain/track_progress.dart';
import 'catalog_providers.dart';

final FutureProvider<List<SubjectOverview>> subjectOverviewsProvider =
    FutureProvider<List<SubjectOverview>>((Ref ref) async {
  final List<Subject> subjects = await ref.watch(subjectsProvider.future);

  final List<SubjectOverview> overviews = <SubjectOverview>[];
  for (final Subject subject in subjects) {
    final List<Track> tracks =
        await ref.watch(tracksProvider(subject.id).future);

    int? completed;
    int? total;
    if (tracks.isNotEmpty) {
      final TrackProgress progress =
          await ref.watch(trackProgressProvider(tracks.first.id).future);
      if (progress.completedLessons > 0) {
        completed = progress.completedLessons;
        total = progress.totalLessons;
      }
    }

    overviews.add(
      SubjectOverview(
        subject: subject,
        trackCount: tracks.length,
        completedLessons: completed,
        totalLessons: total,
      ),
    );
  }
  return overviews;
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

final FutureProvider<ResumeTarget?> resumeTargetProvider =
    FutureProvider<ResumeTarget?>((Ref ref) async {
  final List<Subject> subjects = await ref.watch(subjectsProvider.future);

  for (final Subject subject in subjects) {
    final List<Track> tracks =
        await ref.watch(tracksProvider(subject.id).future);
    if (tracks.isEmpty) {
      continue;
    }
    final Track track = tracks.first;
    final TrackProgress progress =
        await ref.watch(trackProgressProvider(track.id).future);
    if (progress.completedLessons <= 0 ||
        progress.completedLessons >= progress.totalLessons) {
      continue;
    }
    final TrackDetail detail =
        await ref.watch(trackDetailProvider(track.id).future);
    if (progress.completedLessons >= detail.lessons.length) {
      continue;
    }
    final int currentIndex = progress.completedLessons;
    return ResumeTarget(
      subjectName: subject.name,
      trackTitle: track.title,
      lessonId: detail.lessons[currentIndex].id,
      lessonTitle: detail.lessons[currentIndex].title,
      completedLessons: progress.completedLessons,
      totalLessons: progress.totalLessons,
    );
  }
  return null;
});
