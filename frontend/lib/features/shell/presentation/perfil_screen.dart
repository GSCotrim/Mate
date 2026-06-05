import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/auth/auth_controller.dart';
import '../../../core/theme/mate_colors.dart';
import '../../../core/theme/mate_typography.dart';
import '../../../shared/widgets/ambient_green.dart';
import '../../profile/presentation/profile_providers.dart';
import '../../progress/domain/streak.dart';
import '../../progress/presentation/streak_providers.dart';

class PerfilScreen extends ConsumerWidget {
  const PerfilScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final String name = ref.watch(userDisplayNameProvider);
    final String? email = ref.watch(userEmailProvider);
    final String? organization = ref.watch(userOrganizationProvider);
    final int? streak = ref.watch(streakProvider).maybeWhen(
          data: (Streak? value) => value?.currentStreak,
          orElse: () => null,
        );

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
              key: const Key('perfil-list'),
              padding: const EdgeInsets.fromLTRB(20, 2, 20, 24),
              children: <Widget>[
                Text(
                  'Perfil',
                  style:
                      textTheme.headlineSmall?.copyWith(letterSpacing: -0.3),
                ),
                const SizedBox(height: 18),
                _ProfileHeader(
                  name: name,
                  email: email,
                  organization: organization,
                ),
                const SizedBox(height: 20),
                _StatsRow(streak: streak),
                const _SectionLabel('Conta'),
                _PfGroup(
                  children: <Widget>[
                    const _PfRow(
                      icon: Icons.notifications_none_rounded,
                      label: 'Notificações',
                      trailing: _PfToggle(on: true),
                    ),
                    _PfRow(
                      icon: Icons.mail_outline_rounded,
                      label: 'Conta e login',
                      sub: email,
                      trailing: const _Chevron(),
                    ),
                    const _PfRow(
                      icon: Icons.tune_rounded,
                      label: 'Preferências',
                      trailing: _Chevron(),
                    ),
                  ],
                ),
                const _SectionLabel('Sobre'),
                const _PfGroup(
                  children: <Widget>[
                    _PfRow(
                      icon: Icons.info_outline_rounded,
                      label: 'Ajuda e suporte',
                      trailing: _Chevron(),
                    ),
                    _PfRow(
                      icon: Icons.menu_book_rounded,
                      label: 'Sobre o Mate',
                      sub: 'versão 0.2',
                      trailing: _Chevron(),
                    ),
                  ],
                ),
                const SizedBox(height: 14),
                _PfGroup(
                  children: <Widget>[
                    _PfRow(
                      key: const Key('sign-out-button'),
                      icon: Icons.logout_rounded,
                      label: 'Sair',
                      danger: true,
                      onTap: () =>
                          ref.read(authControllerProvider.notifier).signOut(),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _ProfileHeader extends StatelessWidget {
  const _ProfileHeader({
    required this.name,
    required this.email,
    required this.organization,
  });

  final String name;
  final String? email;
  final String? organization;

  String get _initials {
    final List<String> parts =
        name.trim().split(RegExp(r'\s+')).where((String p) => p.isNotEmpty)
            .toList();
    if (parts.isEmpty) {
      return '?';
    }
    if (parts.length == 1) {
      return parts.first.substring(0, 1).toUpperCase();
    }
    return (parts.first.substring(0, 1) + parts.last.substring(0, 1))
        .toUpperCase();
  }

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Row(
      crossAxisAlignment: CrossAxisAlignment.center,
      children: <Widget>[
        Container(
          height: 74,
          width: 74,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            color: MateColors.brandGreen,
            shape: BoxShape.circle,
            boxShadow: <BoxShadow>[
              BoxShadow(
                color: MateColors.brandGreen.withValues(alpha: 0.3),
                blurRadius: 16,
                offset: const Offset(0, 6),
              ),
            ],
          ),
          child: Text(
            _initials,
            style: MateTypography.wordmark(
              fontSize: 30,
              color: MateColors.white,
            ).copyWith(fontWeight: FontWeight.w400),
          ),
        ),
        const SizedBox(width: 16),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: <Widget>[
              Text(name, style: textTheme.titleLarge),
              if (organization != null) ...<Widget>[
                const SizedBox(height: 2),
                Text(
                  organization!,
                  style: textTheme.bodySmall?.copyWith(
                    fontSize: 13,
                    color: MateColors.inkSecondary,
                    height: 1.35,
                  ),
                ),
              ],
              const SizedBox(height: 8),
              const _GoogleConnectedChip(),
            ],
          ),
        ),
      ],
    );
  }
}

class _GoogleConnectedChip extends StatelessWidget {
  const _GoogleConnectedChip();

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return DecoratedBox(
      decoration: BoxDecoration(
        color: MateColors.white,
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: MateColors.hairline),
      ),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: <Widget>[
            Text(
              'G',
              style: textTheme.labelSmall?.copyWith(
                color: const Color(0xFF4285F4),
                fontWeight: FontWeight.w700,
                fontSize: 13,
              ),
            ),
            const SizedBox(width: 5),
            Text(
              'Conectada com Google',
              style: textTheme.labelSmall?.copyWith(
                color: MateColors.inkSecondary,
                fontWeight: FontWeight.w600,
                fontSize: 11,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _StatsRow extends StatelessWidget {
  const _StatsRow({required this.streak});

  final int? streak;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: <Widget>[
        const Expanded(
          child: _PfStat(value: '11', label: 'Aulas concluídas'),
        ),
        const SizedBox(width: 10),
        Expanded(
          child: _PfStat(
            value: '${streak ?? 0}',
            label: 'Dias seguidos',
            icon: Icons.local_fire_department_rounded,
            iconColor: MateColors.gold,
          ),
        ),
        const SizedBox(width: 10),
        const Expanded(
          child: _PfStat(value: '1', label: 'Trilha ativa'),
        ),
      ],
    );
  }
}

class _PfStat extends StatelessWidget {
  const _PfStat({
    required this.value,
    required this.label,
    this.icon,
    this.iconColor,
  });

  final String value;
  final String label;
  final IconData? icon;
  final Color? iconColor;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return DecoratedBox(
      decoration: BoxDecoration(
        color: MateColors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: MateColors.hairline),
      ),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 14),
        child: Column(
          children: <Widget>[
            Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: <Widget>[
                if (icon != null) ...<Widget>[
                  Icon(icon, color: iconColor, size: 18),
                  const SizedBox(width: 4),
                ],
                Text(
                  value,
                  style: textTheme.headlineSmall?.copyWith(
                    fontSize: 23,
                    fontWeight: FontWeight.w800,
                    fontFeatures: const <FontFeature>[
                      FontFeature.tabularFigures(),
                    ],
                  ),
                ),
              ],
            ),
            const SizedBox(height: 3),
            Text(
              label,
              textAlign: TextAlign.center,
              style: textTheme.bodySmall?.copyWith(
                fontSize: 11.5,
                color: MateColors.inkSecondary,
                height: 1.2,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _SectionLabel extends StatelessWidget {
  const _SectionLabel(this.text);

  final String text;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(0, 22, 0, 10),
      child: Text(
        text.toUpperCase(),
        style: Theme.of(context).textTheme.labelSmall?.copyWith(
              color: MateColors.inkTertiary,
              fontSize: 11.5,
              fontWeight: FontWeight.w800,
              letterSpacing: 0.5,
            ),
      ),
    );
  }
}

class _PfGroup extends StatelessWidget {
  const _PfGroup({required this.children});

  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    final List<Widget> rows = <Widget>[];
    for (int i = 0; i < children.length; i++) {
      if (i > 0) {
        rows.add(
          const Padding(
            padding: EdgeInsets.only(left: 61),
            child: Divider(height: 1, thickness: 1, color: MateColors.hairline),
          ),
        );
      }
      rows.add(children[i]);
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

class _PfRow extends StatelessWidget {
  const _PfRow({
    required this.icon,
    required this.label,
    this.sub,
    this.trailing,
    this.danger = false,
    this.onTap,
    super.key,
  });

  final IconData icon;
  final String label;
  final String? sub;
  final Widget? trailing;
  final bool danger;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final Color foreground =
        danger ? MateColors.terracotta : MateColors.ink;

    return Material(
      color: MateColors.white,
      child: InkWell(
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(14, 13, 14, 13),
          child: Row(
            children: <Widget>[
              Container(
                height: 34,
                width: 34,
                alignment: Alignment.center,
                decoration: BoxDecoration(
                  color: danger
                      ? MateColors.terracottaSurface
                      : MateColors.brandGreenLight,
                  borderRadius: BorderRadius.circular(10),
                ),
                child: Icon(
                  icon,
                  color:
                      danger ? MateColors.terracotta : MateColors.brandGreen,
                  size: 19,
                ),
              ),
              const SizedBox(width: 13),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: <Widget>[
                    Text(
                      label,
                      style: textTheme.titleSmall?.copyWith(
                        fontSize: 14.5,
                        fontWeight: FontWeight.w600,
                        color: foreground,
                      ),
                    ),
                    if (sub != null) ...<Widget>[
                      const SizedBox(height: 1),
                      Text(
                        sub!,
                        style: textTheme.bodySmall?.copyWith(
                          fontSize: 12,
                          color: MateColors.inkTertiary,
                        ),
                      ),
                    ],
                  ],
                ),
              ),
              if (trailing != null) trailing!,
            ],
          ),
        ),
      ),
    );
  }
}

class _Chevron extends StatelessWidget {
  const _Chevron();

  @override
  Widget build(BuildContext context) {
    return const Icon(
      Icons.chevron_right_rounded,
      color: Color(0xFFC9C5BC),
      size: 18,
    );
  }
}

class _PfToggle extends StatelessWidget {
  const _PfToggle({required this.on});

  final bool on;

  @override
  Widget build(BuildContext context) {
    return Container(
      height: 25,
      width: 42,
      decoration: BoxDecoration(
        color: on ? MateColors.brandGreen : const Color(0xFFD8D4CB),
        borderRadius: BorderRadius.circular(999),
      ),
      child: Stack(
        children: <Widget>[
          AnimatedPositioned(
            duration: const Duration(milliseconds: 150),
            top: 3,
            left: on ? 20 : 3,
            child: Container(
              height: 19,
              width: 19,
              decoration: const BoxDecoration(
                color: MateColors.white,
                shape: BoxShape.circle,
                boxShadow: <BoxShadow>[
                  BoxShadow(
                    color: Color(0x40000000),
                    blurRadius: 2,
                    offset: Offset(0, 1),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}
