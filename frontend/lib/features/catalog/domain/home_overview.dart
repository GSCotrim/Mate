import 'package:flutter/foundation.dart';

import 'resume_target.dart';
import 'subject.dart';
import 'subject_overview.dart';

@immutable
class HomeOverview {
  const HomeOverview({
    required this.subjects,
    this.resumeTarget,
  });

  factory HomeOverview.fromJson(Map<String, dynamic> json) {
    final List<dynamic> subjectsJson = json['subjects'] as List<dynamic>;
    final Map<String, dynamic>? resumeJson =
        json['resumeTarget'] as Map<String, dynamic>?;

    return HomeOverview(
      subjects: subjectsJson
          .map((dynamic item) =>
              _subjectOverviewFromJson(item as Map<String, dynamic>))
          .toList(growable: false),
      resumeTarget:
          resumeJson != null ? ResumeTarget.fromJson(resumeJson) : null,
    );
  }

  static SubjectOverview _subjectOverviewFromJson(Map<String, dynamic> json) {
    return SubjectOverview(
      subject: Subject(
        id: json['id'] as String,
        name: json['name'] as String,
        description: json['description'] as String?,
      ),
      trackCount: json['trackCount'] as int,
      completedLessons: json['completedLessons'] as int,
      totalLessons: json['totalLessons'] as int,
    );
  }

  final List<SubjectOverview> subjects;
  final ResumeTarget? resumeTarget;

  @override
  bool operator ==(Object other) {
    return other is HomeOverview &&
        other.subjects == subjects &&
        other.resumeTarget == resumeTarget;
  }

  @override
  int get hashCode => Object.hash(subjects, resumeTarget);
}
