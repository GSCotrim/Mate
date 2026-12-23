import 'package:flutter/material.dart';

import '../../domain/interactive/interactive_spec.dart';
import '../interactive/interactive_block_view.dart';
import 'lesson_continue_button.dart';

class InteractiveCard extends StatelessWidget {
  const InteractiveCard({
    required this.spec,
    required this.isLast,
    required this.completing,
    required this.onContinue,
    this.prompt,
    super.key,
  });

  final String? prompt;
  final InteractiveSpec spec;
  final bool isLast;
  final bool completing;
  final VoidCallback onContinue;

  static const EdgeInsets _bodyPadding = EdgeInsets.fromLTRB(22, 8, 22, 24);

  @override
  Widget build(BuildContext context) {
    return Column(
      children: <Widget>[
        Expanded(
          child: SingleChildScrollView(
            padding: _bodyPadding,
            child: InteractiveBlockView(prompt: prompt, spec: spec),
          ),
        ),
        LessonContinueButton(
          buttonKey: const Key('lesson-interactive-continue'),
          isLast: isLast,
          completing: completing,
          onPressed: onContinue,
        ),
      ],
    );
  }
}
