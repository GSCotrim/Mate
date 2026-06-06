import 'package:flutter/material.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../core/theme/mate_typography.dart';
import '../../../shared/widgets/ambient_green.dart';
import 'widgets/profile_scaffold.dart';

class AboutScreen extends StatelessWidget {
  const AboutScreen({super.key});

  static const String _version = 'versão 0.2';

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return ProfileScaffold(
      title: 'Sobre o Mate',
      ambient: const AmbientGreen(),
      child: ListView(
        key: const Key('about-list'),
        padding: const EdgeInsets.fromLTRB(20, 16, 20, 24),
        children: <Widget>[
          Center(
            child: Container(
              height: 76,
              width: 76,
              alignment: Alignment.center,
              decoration: const BoxDecoration(
                color: MateColors.brandGreen,
                shape: BoxShape.circle,
              ),
              child: Text(
                'M',
                style: MateTypography.wordmark(
                  fontSize: 34,
                  color: MateColors.white,
                ),
              ),
            ),
          ),
          const SizedBox(height: 16),
          Center(
            child: Text('Mate', style: textTheme.headlineSmall),
          ),
          const SizedBox(height: 4),
          Center(
            child: Text(
              _version,
              style: textTheme.bodySmall?.copyWith(
                color: MateColors.inkTertiary,
              ),
            ),
          ),
          const SizedBox(height: 24),
          Text(
            'O Mate é um aplicativo de preparação para o vestibular e o ENEM, '
            'feito para estudar de forma guiada, no seu ritmo.',
            style: textTheme.bodyMedium?.copyWith(height: 1.6),
          ),
        ],
      ),
    );
  }
}
