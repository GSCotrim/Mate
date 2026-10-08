import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/auth/auth_controller.dart';
import '../../../core/observability/error_reporter.dart';
import '../../../core/theme/mate_colors.dart';

const bool kDevLoginEnabled = bool.fromEnvironment('DEV_LOGIN');

class SignInScreen extends ConsumerStatefulWidget {
  const SignInScreen({super.key});

  @override
  ConsumerState<SignInScreen> createState() => _SignInScreenState();
}

class _SignInScreenState extends ConsumerState<SignInScreen> {
  bool _submitting = false;
  String? _error;

  Future<void> _signIn() async {
    final ErrorReporter errorReporter = ref.read(errorReporterProvider);
    setState(() {
      _submitting = true;
      _error = null;
    });
    try {
      await ref.read(authControllerProvider.notifier).signInWithGoogle();
    } catch (error, stackTrace) {
      _handleSignInFailure(errorReporter, error, stackTrace);
    } finally {
      if (mounted) {
        setState(() {
          _submitting = false;
        });
      }
    }
  }

  Future<void> _signInDev() async {
    final ErrorReporter errorReporter = ref.read(errorReporterProvider);
    setState(() {
      _submitting = true;
      _error = null;
    });
    try {
      await ref.read(authControllerProvider.notifier).signInDev();
    } catch (error, stackTrace) {
      _handleSignInFailure(errorReporter, error, stackTrace);
    } finally {
      if (mounted) {
        setState(() {
          _submitting = false;
        });
      }
    }
  }

  void _handleSignInFailure(
    ErrorReporter errorReporter,
    Object error,
    StackTrace stackTrace,
  ) {
    errorReporter.report(error, stackTrace);
    if (mounted) {
      setState(() {
        _error = 'Não foi possível entrar. Tente novamente.';
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: MateColors.cream,
      body: Stack(
        children: <Widget>[
          const Positioned(
            left: 0,
            right: 0,
            bottom: 0,
            height: 200,
            child: IgnorePointer(child: _BiomeDiscs()),
          ),
          SafeArea(
            left: false,
            right: false,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 32),
              child: Column(
                children: <Widget>[
                  const Spacer(flex: 10),
                  Image.asset(
                    'assets/images/smallerLogo.png',
                    key: const Key('sign-in-wordmark'),
                    width: 200,
                    semanticLabel: 'mate',
                  ),
                  const Spacer(flex: 13),
                  ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: 360),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: <Widget>[
                        _GoogleSignInButton(
                          submitting: _submitting,
                          onPressed: _submitting ? null : _signIn,
                        ),
                        if (kDevLoginEnabled) ...<Widget>[
                          const SizedBox(height: 8),
                          TextButton(
                            key: const Key('sign-in-dev-button'),
                            onPressed: _submitting ? null : _signInDev,
                            child: const Text('Entrar (dev)'),
                          ),
                        ],
                        if (_error != null) ...<Widget>[
                          const SizedBox(height: 16),
                          Text(
                            _error!,
                            key: const Key('sign-in-error'),
                            style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                                  color: Theme.of(context).colorScheme.error,
                                ),
                            textAlign: TextAlign.center,
                          ),
                        ],
                        const SizedBox(height: 16),
                        ConstrainedBox(
                          constraints: const BoxConstraints(maxWidth: 270),
                          child: Text(
                            'Ao continuar, você concorda com os Termos de Uso '
                            'e a Política de Privacidade.',
                            style: Theme.of(context).textTheme.bodySmall?.copyWith(
                                  color: MateColors.inkTertiary,
                                  height: 1.5,
                                ),
                            textAlign: TextAlign.center,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const Spacer(flex: 5),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _GoogleSignInButton extends StatelessWidget {
  const _GoogleSignInButton({
    required this.submitting,
    required this.onPressed,
  });

  final bool submitting;
  final VoidCallback? onPressed;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return SizedBox(
      width: double.infinity,
      child: DecoratedBox(
        decoration: BoxDecoration(
          color: MateColors.white,
          borderRadius: BorderRadius.circular(10),
          border: Border.all(color: const Color(0xFFDADCE0)),
          boxShadow: const <BoxShadow>[
            BoxShadow(
              color: Color(0x0F000000),
              blurRadius: 2,
              offset: Offset(0, 1),
            ),
          ],
        ),
        child: Material(
          color: Colors.transparent,
          borderRadius: BorderRadius.circular(10),
          child: InkWell(
            key: const Key('sign-in-google-button'),
            borderRadius: BorderRadius.circular(10),
            onTap: onPressed,
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 15, horizontal: 20),
              child: submitting
                  ? const Center(
                      child: SizedBox(
                        height: 22,
                        width: 22,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      ),
                    )
                  : Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: <Widget>[
                        const _GoogleMark(),
                        const SizedBox(width: 12),
                        Text(
                          'Entrar com Google',
                          style: textTheme.labelLarge?.copyWith(
                            fontSize: 15.5,
                            fontWeight: FontWeight.w700,
                            color: const Color(0xFF3C4043),
                          ),
                        ),
                      ],
                    ),
            ),
          ),
        ),
      ),
    );
  }
}

class _GoogleMark extends StatelessWidget {
  const _GoogleMark();

  @override
  Widget build(BuildContext context) {
    return Image.asset(
      'assets/images/google_g.png',
      height: 19,
      width: 19,
      filterQuality: FilterQuality.medium,
      semanticLabel: 'Google',
    );
  }
}

class _BiomeDiscs extends StatelessWidget {
  const _BiomeDiscs();

  @override
  Widget build(BuildContext context) {
    return const Stack(
      children: <Widget>[
        Positioned(
          left: -120,
          bottom: -300,
          child: _Disc(size: 460, color: MateColors.biomeDiscPale),
        ),
        Positioned(
          right: -130,
          bottom: -290,
          child: _Disc(size: 420, color: MateColors.biomeDiscSoft),
        ),
        Positioned(
          left: 90,
          bottom: -270,
          child: _Disc(size: 360, color: MateColors.biomeDiscMoss),
        ),
      ],
    );
  }
}

class _Disc extends StatelessWidget {
  const _Disc({required this.size, required this.color});

  final double size;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(color: color, shape: BoxShape.circle),
    );
  }
}
