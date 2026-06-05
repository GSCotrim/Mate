import 'package:flutter/material.dart';

import '../../../../core/content/lesson_content.dart';
import '../../../../core/theme/mate_colors.dart';

class VerdictBar extends StatelessWidget {
  const VerdictBar.unanswered({
    required this.onSubmit,
    this.isSubmitting = false,
    this.canSubmit = true,
    super.key,
  })  : isCorrect = false,
        message = null,
        onContinue = null,
        onRetry = null;

  const VerdictBar.correct({
    required this.message,
    required this.onContinue,
    super.key,
  })  : isCorrect = true,
        isSubmitting = false,
        canSubmit = false,
        onSubmit = null,
        onRetry = null;

  const VerdictBar.wrong({
    required this.message,
    required this.onRetry,
    super.key,
  })  : isCorrect = false,
        isSubmitting = false,
        canSubmit = false,
        onSubmit = null,
        onContinue = null;

  final bool isCorrect;
  final bool isSubmitting;
  final bool canSubmit;
  final String? message;
  final VoidCallback? onSubmit;
  final VoidCallback? onContinue;
  final VoidCallback? onRetry;

  bool get _isVerdict => onSubmit == null;

  @override
  Widget build(BuildContext context) {
    if (!_isVerdict) {
      return _UnansweredBar(
        onSubmit: onSubmit,
        isSubmitting: isSubmitting,
        canSubmit: canSubmit,
      );
    }
    return isCorrect
        ? _VerdictPanel.correct(message: message, onContinue: onContinue!)
        : _VerdictPanel.wrong(message: message, onRetry: onRetry!);
  }
}

class _UnansweredBar extends StatelessWidget {
  const _UnansweredBar({
    required this.onSubmit,
    required this.isSubmitting,
    required this.canSubmit,
  });

  final VoidCallback? onSubmit;
  final bool isSubmitting;
  final bool canSubmit;

  @override
  Widget build(BuildContext context) {
    return _BarContainer(
      background: Colors.transparent,
      borderColor: Colors.transparent,
      child: SizedBox(
        width: double.infinity,
        child: FilledButton(
          key: const Key('verdict-submit'),
          onPressed: (canSubmit && !isSubmitting) ? onSubmit : null,
          style: FilledButton.styleFrom(
            backgroundColor: MateColors.brandGreen,
            foregroundColor: MateColors.white,
            disabledBackgroundColor: Colors.transparent,
            disabledForegroundColor: MateColors.inkTertiary,
            padding: const EdgeInsets.symmetric(vertical: 16),
          ).copyWith(
            side: WidgetStateProperty.resolveWith((states) {
              if (states.contains(WidgetState.disabled)) {
                return const BorderSide(color: MateColors.inkTertiary);
              }
              return BorderSide.none;
            }),
          ),
          child: isSubmitting
              ? const SizedBox(
                  height: 20,
                  width: 20,
                  child: CircularProgressIndicator(
                    strokeWidth: 2,
                    color: MateColors.white,
                  ),
                )
              : const Text('Verificar'),
        ),
      ),
    );
  }
}

class _VerdictPanel extends StatelessWidget {
  const _VerdictPanel.correct({
    required this.message,
    required VoidCallback onContinue,
  })  : isCorrect = true,
        onAction = onContinue;

  const _VerdictPanel.wrong({
    required this.message,
    required VoidCallback onRetry,
  })  : isCorrect = false,
        onAction = onRetry;

  final bool isCorrect;
  final String? message;
  final VoidCallback onAction;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final Color background =
        isCorrect ? MateColors.successSurface : MateColors.terracottaSurface;
    final Color accent =
        isCorrect ? MateColors.brandGreen : MateColors.terracotta;
    final Color headlineColor =
        isCorrect ? MateColors.brandGreenDark : MateColors.terracottaOnSurface;
    final String headline =
        isCorrect ? 'Boa! Resposta certa.' : 'Não foi dessa vez.';

    return _BarContainer(
      background: background,
      borderColor: accent.withValues(alpha: 0.18),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: <Widget>[
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: <Widget>[
              Container(
                height: 28,
                width: 28,
                decoration: BoxDecoration(color: accent, shape: BoxShape.circle),
                child: Icon(
                  isCorrect ? Icons.check : Icons.close,
                  color: MateColors.white,
                  size: 18,
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Text(
                  headline,
                  key: const Key('verdict-headline'),
                  style: textTheme.titleMedium?.copyWith(
                    color: headlineColor,
                    fontWeight: FontWeight.w800,
                    fontSize: 17,
                  ),
                ),
              ),
            ],
          ),
          if (message != null && message!.isNotEmpty) ...<Widget>[
            const SizedBox(height: 8),
            Padding(
              padding: const EdgeInsets.only(left: 38),
              child: LessonContent(
                key: const Key('verdict-message'),
                markdown: message!,
                style: textTheme.bodyMedium?.copyWith(
                  color: headlineColor,
                  height: 1.55,
                ),
              ),
            ),
          ],
          const SizedBox(height: 14),
          SizedBox(
            width: double.infinity,
            child: isCorrect
                ? FilledButton.icon(
                    key: const Key('verdict-continue'),
                    onPressed: onAction,
                    icon: const Icon(Icons.arrow_forward, size: 18),
                    label: const Text('Continuar'),
                    style: FilledButton.styleFrom(
                      backgroundColor: MateColors.brandGreen,
                      foregroundColor: MateColors.white,
                      padding: const EdgeInsets.symmetric(vertical: 16),
                    ),
                  )
                : FilledButton.icon(
                    key: const Key('verdict-retry'),
                    onPressed: onAction,
                    icon: const Icon(Icons.refresh, size: 18),
                    label: const Text('Tentar de novo'),
                    style: FilledButton.styleFrom(
                      backgroundColor: MateColors.gold,
                      foregroundColor: MateColors.goldOnSurface,
                      padding: const EdgeInsets.symmetric(vertical: 16),
                    ),
                  ),
          ),
        ],
      ),
    );
  }
}

class _BarContainer extends StatelessWidget {
  const _BarContainer({
    required this.background,
    required this.borderColor,
    required this.child,
  });

  final Color background;
  final Color borderColor;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.fromLTRB(16, 14, 16, 14),
      decoration: BoxDecoration(
        color: background,
        border: Border(top: BorderSide(color: borderColor)),
      ),
      child: child,
    );
  }
}
