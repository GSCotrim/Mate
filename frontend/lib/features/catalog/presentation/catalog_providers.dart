import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/catalog_repository.dart';
import '../domain/subject.dart';
import '../domain/track.dart';
import '../domain/track_detail.dart';
import '../domain/track_progress.dart';

final FutureProvider<List<Subject>> subjectsProvider =
    FutureProvider<List<Subject>>((Ref ref) {
  return ref.watch(catalogRepositoryProvider).fetchSubjects();
});

final FutureProviderFamily<List<Track>, String> tracksProvider =
    FutureProvider.family<List<Track>, String>((Ref ref, String subjectId) {
  return ref.watch(catalogRepositoryProvider).fetchTracks(subjectId);
});

final FutureProviderFamily<Subject?, String> subjectByIdProvider =
    FutureProvider.family<Subject?, String>((Ref ref, String subjectId) async {
  final List<Subject> subjects = await ref.watch(subjectsProvider.future);
  for (final Subject subject in subjects) {
    if (subject.id == subjectId) {
      return subject;
    }
  }
  return null;
});

final FutureProviderFamily<TrackDetail, String> trackDetailProvider =
    FutureProvider.family<TrackDetail, String>((Ref ref, String trackId) {
  return ref.watch(catalogRepositoryProvider).fetchTrackDetail(trackId);
});

final FutureProviderFamily<TrackProgress, String> trackProgressProvider =
    FutureProvider.family<TrackProgress, String>((Ref ref, String trackId) {
  return ref.watch(catalogRepositoryProvider).fetchTrackProgress(trackId);
});
