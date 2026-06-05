import 'package:flutter/material.dart';

import '../../core/theme/mate_colors.dart';

class AmbientGreen extends StatelessWidget {
  const AmbientGreen({super.key});

  @override
  Widget build(BuildContext context) {
    return const Positioned.fill(
      child: IgnorePointer(
        child: ClipRect(
          child: Stack(
            children: <Widget>[
              Positioned(
                left: -150,
                top: -120,
                child: _Disc(size: 320, color: MateColors.biomeDiscPale),
              ),
              Positioned(
                right: -130,
                top: 60,
                child: _Disc(size: 260, color: MateColors.biomeDiscMoss),
              ),
              Positioned(
                left: -90,
                bottom: -160,
                child: _Disc(size: 360, color: MateColors.biomeDiscSoft),
              ),
            ],
          ),
        ),
      ),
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
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.55),
        shape: BoxShape.circle,
      ),
    );
  }
}
