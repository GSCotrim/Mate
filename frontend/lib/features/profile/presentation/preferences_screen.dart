import 'package:flutter/material.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/ambient_green.dart';
import 'widgets/profile_scaffold.dart';

class PreferencesScreen extends StatefulWidget {
  const PreferencesScreen({super.key});

  @override
  State<PreferencesScreen> createState() => _PreferencesScreenState();
}

class _PreferencesScreenState extends State<PreferencesScreen> {
  bool _dailyReminder = true;
  bool _streakAlerts = true;
  bool _soundEffects = false;

  @override
  Widget build(BuildContext context) {
    return ProfileScaffold(
      title: 'Preferências',
      ambient: const AmbientGreen(),
      child: ListView(
        key: const Key('preferences-list'),
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        children: <Widget>[
          _PreferenceGroup(
            children: <Widget>[
              _PreferenceToggle(
                label: 'Lembrete diário de estudo',
                value: _dailyReminder,
                onChanged: (bool next) =>
                    setState(() => _dailyReminder = next),
              ),
              _PreferenceToggle(
                label: 'Avisos de ofensiva',
                value: _streakAlerts,
                onChanged: (bool next) => setState(() => _streakAlerts = next),
              ),
              _PreferenceToggle(
                label: 'Efeitos sonoros',
                value: _soundEffects,
                onChanged: (bool next) => setState(() => _soundEffects = next),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _PreferenceGroup extends StatelessWidget {
  const _PreferenceGroup({required this.children});

  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    final List<Widget> rows = <Widget>[];
    for (int index = 0; index < children.length; index++) {
      if (index > 0) {
        rows.add(
          const Padding(
            padding: EdgeInsets.symmetric(horizontal: 16),
            child: Divider(
              height: 1,
              thickness: 1,
              color: MateColors.hairline,
            ),
          ),
        );
      }
      rows.add(children[index]);
    }

    return DecoratedBox(
      decoration: BoxDecoration(
        color: MateColors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: MateColors.hairline),
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(16),
        child: Column(children: rows),
      ),
    );
  }
}

class _PreferenceToggle extends StatelessWidget {
  const _PreferenceToggle({
    required this.label,
    required this.value,
    required this.onChanged,
  });

  final String label;
  final bool value;
  final ValueChanged<bool> onChanged;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 6, 10, 6),
      child: Row(
        children: <Widget>[
          Expanded(
            child: Text(
              label,
              style: textTheme.titleSmall?.copyWith(
                fontSize: 14.5,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
          Switch(
            value: value,
            onChanged: onChanged,
            activeTrackColor: MateColors.brandGreen,
          ),
        ],
      ),
    );
  }
}
