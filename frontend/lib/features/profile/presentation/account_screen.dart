import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/ambient_green.dart';
import 'profile_providers.dart';
import 'widgets/profile_scaffold.dart';

class AccountScreen extends ConsumerWidget {
  const AccountScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final String name = ref.watch(userDisplayNameProvider);
    final String? email = ref.watch(userEmailProvider);
    final String? organization = ref.watch(userOrganizationProvider);

    return ProfileScaffold(
      title: 'Conta e login',
      ambient: const AmbientGreen(),
      child: ListView(
        key: const Key('account-list'),
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        children: <Widget>[
          _ProfileField(label: 'Nome', value: name),
          const SizedBox(height: 12),
          _ProfileField(label: 'E-mail', value: email ?? 'não informado'),
          const SizedBox(height: 12),
          _ProfileField(
            label: 'Instituição',
            value: organization ?? 'não informado',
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
                    Icons.lock_outline_rounded,
                    color: MateColors.brandGreen,
                    size: 20,
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Text(
                      'Sua conta está conectada com o Google. Os dados são '
                      'gerenciados por lá.',
                      style: textTheme.bodySmall?.copyWith(
                        fontSize: 12.5,
                        color: MateColors.inkSecondary,
                        height: 1.4,
                      ),
                    ),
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

class _ProfileField extends StatelessWidget {
  const _ProfileField({required this.label, required this.value});

  final String label;
  final String value;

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
        padding: const EdgeInsets.fromLTRB(16, 13, 16, 13),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: <Widget>[
            Text(
              label.toUpperCase(),
              style: textTheme.labelSmall?.copyWith(
                color: MateColors.inkTertiary,
                fontSize: 11,
                fontWeight: FontWeight.w800,
                letterSpacing: 0.5,
              ),
            ),
            const SizedBox(height: 4),
            Text(
              value,
              style: textTheme.titleSmall?.copyWith(
                fontSize: 15,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
