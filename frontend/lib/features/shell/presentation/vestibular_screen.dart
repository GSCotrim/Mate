import 'package:flutter/material.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/ambient_green.dart';

class VestibularScreen extends StatelessWidget {
  const VestibularScreen({super.key});

  static const List<_Vestibular> _exams = <_Vestibular>[
    _Vestibular(
      name: 'ENEM',
      meta: 'Questões por tema · todas as matérias',
    ),
    _Vestibular(
      name: 'Fuvest',
      meta: 'Provas anteriores comentadas',
    ),
    _Vestibular(
      name: 'Unicamp',
      meta: 'Treine por habilidade',
    ),
  ];

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;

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
              key: const Key('vestibular-list'),
              padding: const EdgeInsets.fromLTRB(20, 6, 20, 24),
              children: <Widget>[
                Row(
                  crossAxisAlignment: CrossAxisAlignment.center,
                  children: <Widget>[
                    Text(
                      'Vestibular',
                      style:
                          textTheme.headlineSmall?.copyWith(letterSpacing: -0.3),
                    ),
                    const SizedBox(width: 9),
                    const _ComingSoonPill(),
                  ],
                ),
                const SizedBox(height: 3),
                Text(
                  'Só exercícios — treine direto para a prova, por exame.',
                  style: textTheme.bodyMedium?.copyWith(height: 1.5),
                ),
                const SizedBox(height: 22),
                for (int i = 0; i < _exams.length; i++) ...<Widget>[
                  _VestibularRow(exam: _exams[i]),
                  if (i != _exams.length - 1) const SizedBox(height: 10),
                ],
                const SizedBox(height: 22),
                Center(
                  child: Text(
                    'Mais provas chegando em breve.',
                    style: textTheme.bodySmall?.copyWith(
                      color: MateColors.inkTertiary,
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _ComingSoonPill extends StatelessWidget {
  const _ComingSoonPill();

  static const Color _foreground = Color(0xFF9A7A10);
  static const Color _background = Color(0xFFFEF9E7);

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 3),
      decoration: BoxDecoration(
        color: _background,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Text(
        'EM BREVE',
        style: Theme.of(context).textTheme.labelSmall?.copyWith(
              color: _foreground,
              fontSize: 9.5,
              fontWeight: FontWeight.w800,
              letterSpacing: 0.4,
            ),
      ),
    );
  }
}

class _Vestibular {
  const _Vestibular({required this.name, required this.meta});

  final String name;
  final String meta;
}

class _VestibularRow extends StatelessWidget {
  const _VestibularRow({required this.exam});

  final _Vestibular exam;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;

    return DecoratedBox(
      decoration: BoxDecoration(
        color: MateColors.white,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: MateColors.hairline),
        boxShadow: const <BoxShadow>[
          BoxShadow(
            color: Color(0x0A000000),
            blurRadius: 2,
            offset: Offset(0, 1),
          ),
        ],
      ),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(15, 13, 15, 13),
        child: Row(
          children: <Widget>[
            Container(
              height: 42,
              width: 42,
              alignment: Alignment.center,
              decoration: BoxDecoration(
                color: MateColors.brandGreenLight,
                borderRadius: BorderRadius.circular(12),
              ),
              child: const Icon(
                Icons.adjust_rounded,
                color: MateColors.brandGreen,
                size: 22,
              ),
            ),
            const SizedBox(width: 13),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: <Widget>[
                  Text(
                    exam.name,
                    style: textTheme.titleMedium?.copyWith(fontSize: 15.5),
                  ),
                  const SizedBox(height: 1),
                  Text(
                    exam.meta,
                    style: textTheme.bodySmall?.copyWith(
                      fontSize: 12,
                      color: MateColors.inkSecondary,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 8),
            const Icon(
              Icons.chevron_right_rounded,
              color: Color(0xFFC9C5BC),
              size: 20,
            ),
          ],
        ),
      ),
    );
  }
}
