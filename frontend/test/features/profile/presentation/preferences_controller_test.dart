import 'package:flutter_test/flutter_test.dart';
import 'package:mate/features/profile/presentation/preferences_controller.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  test('loads defaults when nothing is stored', () async {
    SharedPreferences.setMockInitialValues(<String, Object>{});
    final SharedPreferences prefs = await SharedPreferences.getInstance();

    final PreferencesController controller = PreferencesController(prefs);

    expect(controller.state, UserPreferences.defaults);
  });

  test('persists a toggle and reloads it on a fresh controller', () async {
    SharedPreferences.setMockInitialValues(<String, Object>{});
    final SharedPreferences prefs = await SharedPreferences.getInstance();

    final PreferencesController controller = PreferencesController(prefs);
    await controller.setSoundEffects(true);
    await controller.setDailyReminder(false);

    expect(controller.state.soundEffects, isTrue);
    expect(controller.state.dailyReminder, isFalse);

    final PreferencesController reloaded = PreferencesController(prefs);
    expect(reloaded.state.soundEffects, isTrue);
    expect(reloaded.state.dailyReminder, isFalse);
    expect(reloaded.state.streakAlerts, isTrue);
  });
}
