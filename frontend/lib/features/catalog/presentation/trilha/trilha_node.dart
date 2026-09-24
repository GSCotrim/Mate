import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';
import '../../../../shared/widgets/progress_ring.dart';
import 'trilha_node_state.dart';

class TrilhaNode extends StatelessWidget {
  const TrilhaNode({
    required this.state,
    required this.index,
    this.percent,
    super.key,
  });

  final TrilhaNodeState state;
  final int index;
  final int? percent;

  static const double doneSize = 58;
  static const double currentSize = 70;
  static const double lockedSize = 58;
  static const double haloPadding = 14;
  static const double ringStrokeWidth = 2;
  static const double doneRingPadding = 10;
  static const int fullPercent = 100;

  static double sizeFor(TrilhaNodeState state) {
    return state == TrilhaNodeState.current ? currentSize : doneSize;
  }

  Key get _ringKey => Key('trilha-progress-ring-$index');

  @override
  Widget build(BuildContext context) {
    switch (state) {
      case TrilhaNodeState.done:
        return SizedBox(
          height: doneSize,
          width: doneSize,
          child: Stack(
            clipBehavior: Clip.none,
            alignment: Alignment.center,
            children: <Widget>[
              OverflowBox(
                maxWidth: doneSize + doneRingPadding,
                maxHeight: doneSize + doneRingPadding,
                child: ProgressRing(
                  key: _ringKey,
                  value: fullPercent,
                  total: fullPercent,
                  size: doneSize + doneRingPadding,
                  strokeWidth: ringStrokeWidth,
                  color: MateColors.gold,
                ),
              ),
              Container(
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
              ),
            ],
          ),
        );
      case TrilhaNodeState.current:
        return SizedBox(
          height: currentSize,
          width: currentSize,
          child: Stack(
            clipBehavior: Clip.none,
            alignment: Alignment.center,
            children: <Widget>[
              if (percent != null && percent! > 0)
                OverflowBox(
                  maxWidth: currentSize + haloPadding,
                  maxHeight: currentSize + haloPadding,
                  child: ProgressRing(
                    key: _ringKey,
                    value: percent!,
                    total: fullPercent,
                    size: currentSize + haloPadding,
                    strokeWidth: ringStrokeWidth,
                    color: MateColors.gold,
                  ),
                )
              else
                Container(
                  height: currentSize + haloPadding,
                  width: currentSize + haloPadding,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    border: Border.all(
                      color: MateColors.gold.withValues(alpha: 0.45),
                      width: ringStrokeWidth,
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
