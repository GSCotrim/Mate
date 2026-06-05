import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';

class CelebrationAnimation extends StatelessWidget {
  const CelebrationAnimation({super.key});

  @override
  Widget build(BuildContext context) {
    return const ConfettiLayer();
  }
}

class CelebrationMedallion extends StatefulWidget {
  const CelebrationMedallion({super.key});

  @override
  State<CelebrationMedallion> createState() => _CelebrationMedallionState();
}

class _CelebrationMedallionState extends State<CelebrationMedallion>
    with SingleTickerProviderStateMixin {
  late final AnimationController _controller;
  late final Animation<double> _pop;
  late final Animation<double> _ring;

  @override
  void initState() {
    super.initState();
    _controller = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 700),
    );
    _pop = CurvedAnimation(
      parent: _controller,
      curve: const Interval(0, 0.6, curve: Curves.elasticOut),
    );
    _ring = CurvedAnimation(
      parent: _controller,
      curve: const Interval(0.3, 1, curve: Curves.easeOut),
    );
    _controller.forward();
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      height: 128,
      width: 128,
      child: AnimatedBuilder(
        animation: _controller,
        builder: (BuildContext context, Widget? child) {
          return Stack(
            alignment: Alignment.center,
            children: <Widget>[
              Opacity(
                opacity: (1 - _ring.value) * 0.5,
                child: Transform.scale(
                  scale: 0.7 + _ring.value * 0.6,
                  child: Container(
                    height: 108,
                    width: 108,
                    decoration: BoxDecoration(
                      shape: BoxShape.circle,
                      border: Border.all(color: MateColors.brandGreen, width: 2),
                    ),
                  ),
                ),
              ),
              Transform.scale(
                scale: _pop.value.clamp(0.0, 1.0),
                child: child,
              ),
            ],
          );
        },
        child: Container(
          height: 108,
          width: 108,
          decoration: const BoxDecoration(
            color: MateColors.brandGreen,
            shape: BoxShape.circle,
            boxShadow: <BoxShadow>[
              BoxShadow(
                color: Color(0x592D7A4F),
                blurRadius: 30,
                offset: Offset(0, 12),
              ),
            ],
          ),
          child: const Icon(Icons.check, color: MateColors.white, size: 56),
        ),
      ),
    );
  }
}

class ConfettiLayer extends StatefulWidget {
  const ConfettiLayer({super.key});

  static const List<_Confetto> _pieces = <_Confetto>[
    _Confetto(0.10, 0.16, 11, true, MateColors.gold),
    _Confetto(0.80, 0.20, 9, false, MateColors.brandGreen),
    _Confetto(0.18, 0.30, 8, true, MateColors.terracotta),
    _Confetto(0.86, 0.32, 10, false, MateColors.subjectFisica),
    _Confetto(0.66, 0.13, 8, false, MateColors.gold),
    _Confetto(0.32, 0.12, 7, true, MateColors.brandGreen),
    _Confetto(0.78, 0.42, 9, false, MateColors.subjectBiologia),
    _Confetto(0.14, 0.42, 10, true, MateColors.gold),
  ];

  @override
  State<ConfettiLayer> createState() => _ConfettiLayerState();
}

class _ConfettiLayerState extends State<ConfettiLayer>
    with SingleTickerProviderStateMixin {
  late final AnimationController _controller;

  @override
  void initState() {
    super.initState();
    _controller = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 900),
    )..forward();
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return IgnorePointer(
      child: LayoutBuilder(
        builder: (BuildContext context, BoxConstraints constraints) {
          final double w = constraints.maxWidth;
          final double h = constraints.maxHeight;
          return AnimatedBuilder(
            animation: _controller,
            builder: (BuildContext context, Widget? child) {
              return Stack(
                children: <Widget>[
                  for (int i = 0; i < ConfettiLayer._pieces.length; i++)
                    _buildPiece(ConfettiLayer._pieces[i], i, w, h),
                ],
              );
            },
          );
        },
      ),
    );
  }

  Widget _buildPiece(_Confetto piece, int index, double w, double h) {
    final double start = (index % 4) * 0.08;
    final double t = ((_controller.value - start) / (1 - start)).clamp(0.0, 1.0);
    final double eased = Curves.easeOut.transform(t);
    return Positioned(
      left: piece.dx * w,
      top: piece.dy * h - (1 - eased) * 14,
      child: Opacity(
        opacity: eased,
        child: Transform.scale(
          scale: eased,
          child: Container(
            width: piece.size,
            height: piece.size,
            decoration: BoxDecoration(
              color: piece.color,
              borderRadius: BorderRadius.circular(piece.round ? piece.size : 3),
            ),
          ),
        ),
      ),
    );
  }
}

class _Confetto {
  const _Confetto(this.dx, this.dy, this.size, this.round, this.color);

  final double dx;
  final double dy;
  final double size;
  final bool round;
  final Color color;
}
