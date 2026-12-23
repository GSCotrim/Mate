import 'package:flutter/material.dart';

import '../../domain/interactive/interactive_spec.dart';
import 'function_explorer_view.dart';

class InteractiveBlockView extends StatelessWidget {
  const InteractiveBlockView({required this.spec, this.prompt, super.key});

  final String? prompt;
  final InteractiveSpec spec;

  static const double _promptSpacing = 16;

  @override
  Widget build(BuildContext context) {
    final String? promptText = prompt;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: <Widget>[
        if (promptText != null) ...<Widget>[
          Text(
            promptText,
            key: const Key('interactive-prompt'),
            style: Theme.of(context).textTheme.bodyLarge,
          ),
          const SizedBox(height: _promptSpacing),
        ],
        switch (spec) {
          final FunctionExplorerSpec explorer =>
            FunctionExplorerView(spec: explorer),
        },
      ],
    );
  }
}
