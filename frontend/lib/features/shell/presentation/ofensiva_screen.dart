import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/ambient_green.dart';
import '../../progress/domain/streak.dart';
import '../../progress/presentation/streak_providers.dart';

class OfensivaScreen extends ConsumerWidget {
  const OfensivaScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final AsyncValue<Streak?> streak = ref.watch(streakProvider);

    return Scaffold(
      backgroundColor: MateColors.cream,
      body: Stack(
        children: <Widget>[
          const AmbientGreen(),
          SafeArea(
            bottom: false,
            left: false,
            right: false,
            child: ListView(
              key: const Key('ofensiva-list'),
              padding: const EdgeInsets.fromLTRB(22, 8, 22, 24),
              children: <Widget>[
                Text(
                  'Ofensiva',
                  style:
                      textTheme.headlineSmall?.copyWith(letterSpacing: -0.3),
                ),
                const SizedBox(height: 18),
                streak.when(
                  data: (Streak? value) => value == null
                      ? const _OfensivaDisabled()
                      : _OfensivaContent(streak: value),
                  loading: () => const Padding(
                    padding: EdgeInsets.only(top: 60),
                    child: Center(
                      key: Key('loading'),
                      child: CircularProgressIndicator(),
                    ),
                  ),
                  error: (Object error, StackTrace stack) =>
                      const _OfensivaDisabled(),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _OfensivaContent extends StatelessWidget {
  const _OfensivaContent({required this.streak});

  static const Color _flameStroke = Color(0xFFE8923A);
  static const Color _surfaceTop = Color(0xFFFFF6E0);
  static const Color _surfaceBottom = Color(0xFFFDEFC8);
  static const Color _goldText = Color(0xFF9A7A10);
  static const Color _litFlame = Color(0xFFB86F1E);
  static const Color _unlitRing = Color(0xFFDAD6CC);

  static const List<String> _weekLabels = <String>[
    'S',
    'T',
    'Q',
    'Q',
    'S',
    'S',
    'D',
  ];

  final Streak streak;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final int litDays = streak.currentStreak.clamp(0, _weekLabels.length);

    return Column(
      key: const Key('ofensiva-content'),
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: <Widget>[
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 28),
          decoration: BoxDecoration(
            gradient: const LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: <Color>[_surfaceTop, _surfaceBottom],
            ),
            borderRadius: BorderRadius.circular(22),
            border: Border.all(color: MateColors.gold.withValues(alpha: 0.4)),
          ),
          child: Column(
            children: <Widget>[
              const Icon(
                Icons.local_fire_department_rounded,
                color: _flameStroke,
                size: 64,
              ),
              const SizedBox(height: 6),
              Text(
                '${streak.currentStreak}',
                style: textTheme.displaySmall?.copyWith(
                  fontSize: 46,
                  fontWeight: FontWeight.w800,
                  color: MateColors.ink,
                  height: 1,
                  fontFeatures: const <FontFeature>[
                    FontFeature.tabularFigures(),
                  ],
                ),
              ),
              const SizedBox(height: 4),
              Text(
                'dias seguidos',
                style: textTheme.bodyMedium?.copyWith(
                  color: _goldText,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 22),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: <Widget>[
            for (int i = 0; i < _weekLabels.length; i++)
              _DayCell(
                label: _weekLabels[i],
                lit: i < litDays,
                litFlame: _litFlame,
                unlitRing: _unlitRing,
              ),
          ],
        ),
        const SizedBox(height: 24),
        DecoratedBox(
          decoration: BoxDecoration(
            color: MateColors.white,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(color: MateColors.hairline),
          ),
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Row(
              children: <Widget>[
                const Icon(
                  Icons.auto_awesome_rounded,
                  color: MateColors.brandGreen,
                  size: 22,
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: Text.rich(
                    TextSpan(
                      style: textTheme.bodyMedium?.copyWith(
                        color: MateColors.ink,
                      ),
                      children: <InlineSpan>[
                        const TextSpan(text: 'Seu recorde é de '),
                        TextSpan(
                          text: '${streak.longestStreak} dias',
                          style: const TextStyle(fontWeight: FontWeight.w700),
                        ),
                        const TextSpan(text: '. Continue assim!'),
                      ],
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}

class _DayCell extends StatelessWidget {
  const _DayCell({
    required this.label,
    required this.lit,
    required this.litFlame,
    required this.unlitRing,
  });

  final String label;
  final bool lit;
  final Color litFlame;
  final Color unlitRing;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: <Widget>[
        Text(
          label,
          style: Theme.of(context).textTheme.labelSmall?.copyWith(
                color: MateColors.inkTertiary,
                fontWeight: FontWeight.w700,
                fontSize: 12,
              ),
        ),
        const SizedBox(height: 8),
        Container(
          height: 30,
          width: 30,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            color: lit ? MateColors.gold : Colors.transparent,
            shape: BoxShape.circle,
            border: lit ? null : Border.all(color: unlitRing, width: 2),
          ),
          child: lit
              ? Icon(
                  Icons.local_fire_department_rounded,
                  color: litFlame,
                  size: 17,
                )
              : null,
        ),
      ],
    );
  }
}

class _OfensivaDisabled extends StatelessWidget {
  const _OfensivaDisabled();

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Padding(
      key: const Key('ofensiva-disabled'),
      padding: const EdgeInsets.only(top: 60),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: <Widget>[
          Container(
            height: 76,
            width: 76,
            decoration: const BoxDecoration(
              color: MateColors.brandGreenLight,
              shape: BoxShape.circle,
            ),
            child: const Icon(
              Icons.local_fire_department_outlined,
              color: MateColors.brandGreen,
              size: 34,
            ),
          ),
          const SizedBox(height: 18),
          Text(
            'Sua ofensiva começa hoje',
            style: textTheme.headlineSmall,
            textAlign: TextAlign.center,
          ),
          const SizedBox(height: 8),
          Text(
            'Conclua uma aula para iniciar sua sequência de dias.',
            style: textTheme.bodyMedium,
            textAlign: TextAlign.center,
          ),
        ],
      ),
    );
  }
}
