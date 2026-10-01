import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';
import '../../domain/lesson_summary.dart';
import 'biome.dart';
import 'trilha_background_painter.dart';
import 'trilha_geometry.dart';
import 'trilha_node.dart';
import 'trilha_node_state.dart';

class TrilhaScene extends StatelessWidget {
  const TrilhaScene({
    required this.lessons,
    required this.completed,
    required this.currentLessonPercent,
    required this.onTapLesson,
    super.key,
  });

  final List<LessonSummary> lessons;
  final int completed;
  final int? currentLessonPercent;
  final void Function(LessonSummary lesson, TrilhaNodeState state, int index)
      onTapLesson;

  static const double _labelWidth = 120;
  static const double _labelEdgePadding = 12;

  @override
  Widget build(BuildContext context) {
    return LayoutBuilder(
      builder: (BuildContext context, BoxConstraints constraints) {
        final double width = constraints.maxWidth;
        final TrilhaGeometry geometry = TrilhaGeometry(
          count: lessons.length,
          width: width,
        );
        final List<Biome> biomes = _biomesForLessons(lessons.length);

        return SingleChildScrollView(
          child: SizedBox(
            width: width,
            height: geometry.height,
            child: Stack(
              children: <Widget>[
                Positioned.fill(
                  child: CustomPaint(
                    painter: TrilhaBackgroundPainter(
                      geometry: geometry,
                      biomes: biomes,
                    ),
                  ),
                ),
                for (int i = 0; i < lessons.length; i++)
                  ..._nodeWidgets(context, geometry, i),
              ],
            ),
          ),
        );
      },
    );
  }

  List<Biome> _biomesForLessons(int count) {
    if (count <= 0) {
      return const <Biome>[];
    }
    final int slices = count < kBiomes.length ? count : kBiomes.length;
    return kBiomes.sublist(0, slices);
  }

  List<Widget> _nodeWidgets(
    BuildContext context,
    TrilhaGeometry geometry,
    int index,
  ) {
    final LessonSummary lesson = lessons[index];
    final TrilhaNodeState state = trilhaNodeStateFor(index, completed);
    final Offset center = geometry.centerFor(index);
    final double nodeSize = TrilhaNode.sizeFor(state);
    final bool left = geometry.isLeftOfCenter(index);

    final Widget node = Positioned(
      left: center.dx - nodeSize / 2,
      top: center.dy - nodeSize / 2,
      width: nodeSize,
      height: nodeSize,
      child: GestureDetector(
        key: Key('lesson-node-${lesson.id}'),
        behavior: HitTestBehavior.opaque,
        onTap: () => onTapLesson(lesson, state, index),
        child: TrilhaNode(
          state: state,
          index: index,
          percent:
              state == TrilhaNodeState.current ? currentLessonPercent : null,
        ),
      ),
    );

    final Widget label = _label(context, geometry, index, lesson, state, left);

    return <Widget>[node, label];
  }

  Widget _label(
    BuildContext context,
    TrilhaGeometry geometry,
    int index,
    LessonSummary lesson,
    TrilhaNodeState state,
    bool left,
  ) {
    final Offset center = geometry.centerFor(index);
    final double nodeSize = TrilhaNode.sizeFor(state);
    const double gapToNode = 12;
    final TextTheme textTheme = Theme.of(context).textTheme;
    final bool labelLeftOfNode = !left;

    final Widget content = Column(
      crossAxisAlignment:
          labelLeftOfNode ? CrossAxisAlignment.end : CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: <Widget>[
        Text(
          lesson.title,
          textAlign: labelLeftOfNode ? TextAlign.right : TextAlign.left,
          maxLines: 3,
          overflow: TextOverflow.ellipsis,
          style: textTheme.titleSmall?.copyWith(
            fontWeight: FontWeight.w700,
            fontSize: 14,
          ),
        ),
        const SizedBox(height: 2),
        Text(
          _stateHint(state),
          textAlign: labelLeftOfNode ? TextAlign.right : TextAlign.left,
          style: textTheme.bodySmall?.copyWith(color: MateColors.inkTertiary),
        ),
      ],
    );

    if (labelLeftOfNode) {
      final double right = geometry.width - (center.dx - nodeSize / 2 - gapToNode);
      final double available = geometry.width - right - _labelEdgePadding;
      return Positioned(
        right: right,
        top: center.dy - 18,
        width: _labelWidth < available ? _labelWidth : available,
        child: content,
      );
    }
    final double left0 = center.dx + nodeSize / 2 + gapToNode;
    final double available = geometry.width - left0 - _labelEdgePadding;
    return Positioned(
      left: left0,
      top: center.dy - 18,
      width: _labelWidth < available ? _labelWidth : available,
      child: content,
    );
  }

  String _stateHint(TrilhaNodeState state) {
    switch (state) {
      case TrilhaNodeState.done:
        return 'Concluída';
      case TrilhaNodeState.current:
        return (currentLessonPercent ?? 0) > 0 ? 'Em andamento' : 'Não iniciada';
      case TrilhaNodeState.locked:
        return 'Bloqueada';
    }
  }
}
