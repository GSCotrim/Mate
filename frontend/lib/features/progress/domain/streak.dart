import 'package:flutter/foundation.dart';

@immutable
class Streak {
  const Streak({
    required this.currentStreak,
    required this.longestStreak,
    this.lastActivityDate,
  });

  factory Streak.fromJson(Map<String, dynamic> json) {
    return Streak(
      currentStreak: json['currentStreak'] as int,
      longestStreak: json['longestStreak'] as int,
      lastActivityDate: _parseDate(json['lastActivityDate']),
    );
  }

  static DateTime? _parseDate(Object? value) {
    if (value is! String) {
      return null;
    }
    return DateTime.parse(value);
  }

  final int currentStreak;
  final int longestStreak;
  final DateTime? lastActivityDate;

  @override
  bool operator ==(Object other) {
    return other is Streak &&
        other.currentStreak == currentStreak &&
        other.longestStreak == longestStreak &&
        other.lastActivityDate == lastActivityDate;
  }

  @override
  int get hashCode =>
      Object.hash(currentStreak, longestStreak, lastActivityDate);
}
