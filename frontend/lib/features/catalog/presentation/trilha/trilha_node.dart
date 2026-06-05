import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';
import 'trilha_node_state.dart';

class TrilhaNode extends StatelessWidget {
  const TrilhaNode({required this.state, super.key});

  final TrilhaNodeState state;

  static const double doneSize = 58;
  static const double currentSize = 70;
  static const double lockedSize = 58;

  static double sizeFor(TrilhaNodeState state) {
    return state == TrilhaNodeState.current ? currentSize : doneSize;
  }

  @override
  Widget build(BuildContext context) {
    switch (state) {
      case TrilhaNodeState.done:
        return Container(
          height: doneSize,
          width: doneSize,
          alignment: Alignment.center,
          decoration: const BoxDecoration(
            color: MateColors.nodeDone,
            shape: BoxShape.circle,
            boxShadow: <BoxShadow>[
              BoxShadow(
                color: Color(0x4D1A4F33),
                blurRadius: 16,
                offset: Offset(0, 6),
              ),
            ],
          ),
          child: const Icon(
            Icons.check,
            color: MateColors.white,
            size: doneSize * 0.5,
          ),
        );
      case TrilhaNodeState.current:
        return SizedBox(
          height: currentSize,
          width: currentSize,
          child: Stack(
            alignment: Alignment.center,
            children: <Widget>[
              Container(
                height: currentSize + 14,
                width: currentSize + 14,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  border: Border.all(
                    color: MateColors.gold.withValues(alpha: 0.45),
                    width: 2,
                  ),
                ),
              ),
              Container(
                height: currentSize,
                width: currentSize,
                alignment: Alignment.center,
                decoration: BoxDecoration(
                  color: MateColors.white,
                  shape: BoxShape.circle,
                  border: Border.all(color: MateColors.gold, width: 3.5),
                  boxShadow: <BoxShadow>[
                    BoxShadow(
                      color: MateColors.gold.withValues(alpha: 0.30),
                      blurRadius: 16,
                      offset: const Offset(0, 6),
                    ),
                  ],
                ),
                child: Container(
                  height: currentSize * 0.26,
                  width: currentSize * 0.26,
                  decoration: const BoxDecoration(
                    color: MateColors.gold,
                    shape: BoxShape.circle,
                  ),
                ),
              ),
            ],
          ),
        );
      case TrilhaNodeState.locked:
        return Opacity(
          opacity: 0.55,
          child: Container(
            height: lockedSize,
            width: lockedSize,
            alignment: Alignment.center,
            decoration: const BoxDecoration(
              color: MateColors.nodeLock,
              shape: BoxShape.circle,
            ),
            child: const Icon(
              Icons.lock_outline,
              color: MateColors.nodeLockIcon,
              size: lockedSize * 0.4,
            ),
          ),
        );
    }
  }
}
