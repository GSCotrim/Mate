import 'package:flutter/foundation.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

@immutable
class UserPreferences {
  const UserPreferences({
    required this.dailyReminder,
    required this.streakAlerts,
    required this.soundEffects,
  });

  static const UserPreferences defaults = UserPreferences(
    dailyReminder: true,
    streakAlerts: true,
    soundEffects: false,
  );

  final bool dailyReminder;
  final bool streakAlerts;
  final bool soundEffects;

  UserPreferences copyWith({
    bool? dailyReminder,
    bool? streakAlerts,
    bool? soundEffects,
  }) {
    return UserPreferences(
      dailyReminder: dailyReminder ?? this.dailyReminder,
      streakAlerts: streakAlerts ?? this.streakAlerts,
      soundEffects: soundEffects ?? this.soundEffects,
    );
  }

  @override
  bool operator ==(Object other) {
    return other is UserPreferences &&
        other.dailyReminder == dailyReminder &&
        other.streakAlerts == streakAlerts &&
        other.soundEffects == soundEffects;
  }

  @override
  int get hashCode => Object.hash(dailyReminder, streakAlerts, soundEffects);
}

final Provider<SharedPreferences> sharedPreferencesProvider =
    Provider<SharedPreferences>((Ref ref) {
  throw UnimplementedError('sharedPreferencesProvider must be overridden');
});

class PreferencesController extends StateNotifier<UserPreferences> {
  PreferencesController(this._prefs) : super(_load(_prefs));

  PreferencesController.withState(this._prefs, UserPreferences initial)
      : super(initial);

  static const String _dailyReminderKey = 'pref_daily_reminder';
  static const String _streakAlertsKey = 'pref_streak_alerts';
  static const String _soundEffectsKey = 'pref_sound_effects';

  final SharedPreferences _prefs;

  static UserPreferences _load(SharedPreferences prefs) {
    return UserPreferences(
      dailyReminder: prefs.getBool(_dailyReminderKey) ??
          UserPreferences.defaults.dailyReminder,
      streakAlerts: prefs.getBool(_streakAlertsKey) ??
          UserPreferences.defaults.streakAlerts,
      soundEffects: prefs.getBool(_soundEffectsKey) ??
          UserPreferences.defaults.soundEffects,
    );
  }

  Future<void> setDailyReminder(bool value) async {
    state = state.copyWith(dailyReminder: value);
    await _prefs.setBool(_dailyReminderKey, value);
  }

  Future<void> setStreakAlerts(bool value) async {
    state = state.copyWith(streakAlerts: value);
    await _prefs.setBool(_streakAlertsKey, value);
  }

  Future<void> setSoundEffects(bool value) async {
    state = state.copyWith(soundEffects: value);
    await _prefs.setBool(_soundEffectsKey, value);
  }
}

final StateNotifierProvider<PreferencesController, UserPreferences>
    preferencesControllerProvider =
    StateNotifierProvider<PreferencesController, UserPreferences>((Ref ref) {
  return PreferencesController(ref.watch(sharedPreferencesProvider));
});
