import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/progress/domain/streak.dart';

void main() {
  group('Streak.fromJson', () {
    test('parses the counts and the date', () {
      final Streak streak = Streak.fromJson(const <String, dynamic>{
        'currentStreak': 7,
        'longestStreak': 12,
        'lastActivityDate': '2026-06-04',
      });

      expect(streak.currentStreak, 7);
      expect(streak.longestStreak, 12);
      expect(streak.lastActivityDate, DateTime(2026, 6, 4));
    });

    test('tolerates a null lastActivityDate', () {
      final Streak streak = Streak.fromJson(const <String, dynamic>{
        'currentStreak': 0,
        'longestStreak': 0,
        'lastActivityDate': null,
      });

      expect(streak.currentStreak, 0);
      expect(streak.longestStreak, 0);
      expect(streak.lastActivityDate, isNull);
    });

    test('tolerates a missing lastActivityDate key', () {
      final Streak streak = Streak.fromJson(const <String, dynamic>{
        'currentStreak': 3,
        'longestStreak': 5,
      });

      expect(streak.lastActivityDate, isNull);
    });
  });
}
