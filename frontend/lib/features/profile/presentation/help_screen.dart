import 'package:flutter/material.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/ambient_green.dart';
import 'widgets/profile_scaffold.dart';

class HelpScreen extends StatelessWidget {
  const HelpScreen({super.key});

  static const List<_HelpEntry> _entries = <_HelpEntry>[
    _HelpEntry(
      question: 'Como funcionam as trilhas?',
      answer: 'Cada trilha é um caminho guiado de aulas pela matéria. '
          'Conclua uma aula para liberar a próxima.',
    ),
    _HelpEntry(
      question: 'O que é a ofensiva?',
      answer: 'É a sua sequência de dias seguidos estudando. Estude todo dia '
          'para manter a ofensiva ativa.',
    ),
    _HelpEntry(
      question: 'Perdi meu progresso. E agora?',
      answer: 'Seu progresso fica salvo na sua conta. Saia e entre novamente '
          'para sincronizar.',
    ),
  ];

  @override
  Widget build(BuildContext context) {
    return ProfileScaffold(
      title: 'Ajuda e suporte',
      ambient: const AmbientGreen(),
      child: ListView(
        key: const Key('help-list'),
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        children: <Widget>[
          for (final _HelpEntry entry in _entries) ...<Widget>[
            _HelpCard(entry: entry),
            const SizedBox(height: 12),
          ],
        ],
      ),
    );
  }
}

class _HelpEntry {
  const _HelpEntry({required this.question, required this.answer});

  final String question;
  final String answer;
}

class _HelpCard extends StatelessWidget {
  const _HelpCard({required this.entry});

  final _HelpEntry entry;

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
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: <Widget>[
            Text(
              entry.question,
              style: textTheme.titleSmall?.copyWith(
                fontSize: 14.5,
                fontWeight: FontWeight.w700,
              ),
            ),
            const SizedBox(height: 6),
            Text(
              entry.answer,
              style: textTheme.bodyMedium?.copyWith(
                fontSize: 13.5,
                color: MateColors.inkSecondary,
                height: 1.5,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
