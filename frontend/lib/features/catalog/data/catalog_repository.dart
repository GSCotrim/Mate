import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_client.dart';
import '../../../core/auth/auth_controller.dart';
import '../domain/home_overview.dart';
import '../domain/subject.dart';
import '../domain/track.dart';
import '../domain/track_detail.dart';
import '../domain/track_progress.dart';

class CatalogRepository {
  CatalogRepository({required ApiClient apiClient}) : _apiClient = apiClient;

  static const String _subjectsPath = 'subjects';
  static const String _tracksPath = 'tracks';
  static const String _homeOverviewPath = 'home/overview';

  final ApiClient _apiClient;

  Future<List<Subject>> fetchSubjects() async {
    final dynamic body = await _apiClient.get(_subjectsPath);
    return _mapList(body, Subject.fromJson);
  }

  Future<List<Track>> fetchTracks(String subjectId) async {
    final dynamic body =
        await _apiClient.get('$_subjectsPath/$subjectId/$_tracksPath');
    return _mapList(body, Track.fromJson);
  }

  Future<TrackDetail> fetchTrackDetail(String trackId) async {
    final dynamic body = await _apiClient.get('$_tracksPath/$trackId');
    return TrackDetail.fromJson(body as Map<String, dynamic>);
  }

  Future<TrackProgress> fetchTrackProgress(String trackId) async {
    final dynamic body =
        await _apiClient.get('$_tracksPath/$trackId/progress');
    return TrackProgress.fromJson(body as Map<String, dynamic>);
  }

  Future<HomeOverview> fetchHomeOverview() async {
    final dynamic body = await _apiClient.get(_homeOverviewPath);
    return HomeOverview.fromJson(body as Map<String, dynamic>);
  }

  List<T> _mapList<T>(
    dynamic body,
    T Function(Map<String, dynamic>) fromJson,
  ) {
    final List<dynamic> items = body as List<dynamic>;
    return items
        .map((dynamic item) => fromJson(item as Map<String, dynamic>))
        .toList(growable: false);
  }
}

final Provider<CatalogRepository> catalogRepositoryProvider =
    Provider<CatalogRepository>((Ref ref) {
  return CatalogRepository(apiClient: ref.watch(apiClientProvider));
});
