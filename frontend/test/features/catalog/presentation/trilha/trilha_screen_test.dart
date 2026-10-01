import 'dart:async';
import 'dart:typed_data';
import 'dart:ui' as ui;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/catalog/domain/lesson_summary.dart';
import 'package:mate/features/catalog/domain/track_detail.dart';
import 'package:mate/features/catalog/domain/track_progress.dart';
import 'package:mate/features/catalog/presentation/catalog_providers.dart';
import 'package:mate/features/catalog/presentation/trilha/trilha_node.dart';
import 'package:mate/features/catalog/presentation/trilha/trilha_node_state.dart';
import 'package:mate/features/catalog/presentation/trilha/trilha_screen.dart';
import 'package:mate/shared/widgets/progress_ring.dart';

const String _trackId = 't1';

const TrackDetail _detail = TrackDetail(
  id: _trackId,
  title: 'Química — base',
  lessons: <LessonSummary>[
    LessonSummary(
      id: 'l1',
      title: 'Aula 1',
      description: 'Resumo da aula 1.',
      exerciseCount: 7,
      estimatedMinutes: 10,
    ),
    LessonSummary(id: 'l2', title: 'Aula 2'),
    LessonSummary(id: 'l3', title: 'Aula 3'),
  ],
);

Widget _pump(List<Override> overrides, {bool useAppTheme = true}) {
  return ProviderScope(
    overrides: overrides,
    child: MaterialApp(
      theme: useAppTheme ? buildMateTheme() : null,
      home: const TrilhaScreen(trackId: _trackId),
    ),
  );
}

List<Override> _withProgress(
  int completed,
  int total, {
  Map<String, int> lessonPercents = const <String, int>{},
}) {
  return <Override>[
    trackDetailProvider(_trackId).overrideWith((Ref ref) async => _detail),
    trackProgressProvider(_trackId).overrideWith(
      (Ref ref) async => TrackProgress(
        completedLessons: completed,
        totalLessons: total,
        lessonPercents: lessonPercents,
      ),
    ),
  ];
}

const Key _captureBoundaryKey = Key('trilha-capture-boundary');
const double _capturePixelRatio = 3;
const double _captureRegionHalfSize = 45;
const double _nodeCoverRadius = TrilhaNode.currentSize / 2 + 1;
const int _minimumDifferingPixels = 1000;

class _TrilhaCapture {
  const _TrilhaCapture({
    required this.pixels,
    required this.imageWidth,
    required this.nodeCenter,
  });

  final ByteData pixels;
  final int imageWidth;
  final Offset nodeCenter;
}

Future<_TrilhaCapture> _captureCurrentNode(
  WidgetTester tester,
  int percent,
) async {
  await tester.pumpWidget(const SizedBox.shrink());
  await tester.pumpWidget(
    RepaintBoundary(
      key: _captureBoundaryKey,
      child: _pump(
        _withProgress(1, 3, lessonPercents: <String, int>{'l2': percent}),
        useAppTheme: false,
      ),
    ),
  );
  await tester.pumpAndSettle();

  final Offset nodeCenter =
      tester.getCenter(find.byKey(const Key('lesson-node-l2')));
  final RenderRepaintBoundary boundary = tester
      .renderObject<RenderRepaintBoundary>(find.byKey(_captureBoundaryKey));
  final ui.Image image = boundary.toImageSync(pixelRatio: _capturePixelRatio);
  final ByteData? pixels = await tester.binding.runAsync<ByteData?>(
    () => image.toByteData(format: ui.ImageByteFormat.rawRgba),
  );
  final int imageWidth = image.width;
  image.dispose();
  return _TrilhaCapture(
    pixels: pixels!,
    imageWidth: imageWidth,
    nodeCenter: nodeCenter,
  );
}

int _differingPixelsAroundNode(_TrilhaCapture first, _TrilhaCapture second) {
  final int centerX = (first.nodeCenter.dx * _capturePixelRatio).round();
  final int centerY = (first.nodeCenter.dy * _capturePixelRatio).round();
  final int halfSize = (_captureRegionHalfSize * _capturePixelRatio).round();
  final double coveredRadius = _nodeCoverRadius * _capturePixelRatio;
  int differing = 0;
  for (int y = centerY - halfSize; y < centerY + halfSize; y++) {
    for (int x = centerX - halfSize; x < centerX + halfSize; x++) {
      final double distance =
          Offset((x - centerX).toDouble(), (y - centerY).toDouble()).distance;
      if (distance <= coveredRadius) {
        continue;
      }
      final int byteOffset = (y * first.imageWidth + x) * 4;
      if (first.pixels.getUint32(byteOffset) !=
          second.pixels.getUint32(byteOffset)) {
        differing++;
      }
    }
  }
  return differing;
}

void main() {
  testWidgets('renders one node per lesson with done/current/locked split',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump(_withProgress(1, 3)));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('track-trilha')), findsOneWidget);
    expect(find.byKey(const Key('lesson-node-l1')), findsOneWidget);
    expect(find.byKey(const Key('lesson-node-l2')), findsOneWidget);
    expect(find.byKey(const Key('lesson-node-l3')), findsOneWidget);
    expect(find.text('1 de 3 aulas concluídas'), findsOneWidget);

    final Iterable<TrilhaNode> nodes =
        tester.widgetList<TrilhaNode>(find.byType(TrilhaNode));
    expect(nodes.length, 3);
    expect(nodes.elementAt(0).state, TrilhaNodeState.done);
    expect(nodes.elementAt(1).state, TrilhaNodeState.current);
    expect(nodes.elementAt(2).state, TrilhaNodeState.locked);
  });

  testWidgets('tapping a node opens the sheet with title, eyebrow and badge',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump(_withProgress(1, 3)));
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-node-l2')));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('sheet-continue')), findsOneWidget);
    expect(find.text('AULA 2'), findsOneWidget);
    expect(find.text('Aula 2'), findsWidgets);
    expect(find.text('NÃO INICIADA'), findsOneWidget);
  });

  testWidgets(
      'tapping the current lesson node shows the in-progress badge with its percent',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(_withProgress(1, 3, lessonPercents: <String, int>{'l2': 45})),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('lesson-node-l2')));
    await tester.pumpAndSettle();

    expect(find.text('EM ANDAMENTO · 45%'), findsOneWidget);
  });

  testWidgets('fully completed track renders every node as done',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump(_withProgress(3, 3)));
    await tester.pumpAndSettle();

    expect(tester.takeException(), isNull);
    expect(find.byKey(const Key('trilha-progress-ring-0')), findsOneWidget);
    expect(find.byKey(const Key('trilha-progress-ring-1')), findsOneWidget);
    expect(find.byKey(const Key('trilha-progress-ring-2')), findsOneWidget);
    expect(find.byKey(const Key('trilha-progress-ring-3')), findsNothing);
  });

  testWidgets('shows the empty state when there are no lessons',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(<Override>[
        trackDetailProvider(_trackId).overrideWith(
          (Ref ref) async => const TrackDetail(
            id: _trackId,
            title: 'Vazia',
            lessons: <LessonSummary>[],
          ),
        ),
      ]),
    );
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('track-empty')), findsOneWidget);
  });

  testWidgets('current node with percent > 0 renders a progress ring halo',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(_withProgress(1, 3, lessonPercents: <String, int>{'l2': 45})),
    );
    await tester.pumpAndSettle();

    final Finder ringFinder = find.byKey(const Key('trilha-progress-ring-1'));
    expect(ringFinder, findsOneWidget);
    final ProgressRing ring = tester.widget<ProgressRing>(ringFinder);
    expect(ring.value, 45);
    expect(ring.total, 100);
  });

  testWidgets('current node with percent 0 keeps the static halo',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump(_withProgress(1, 3)));
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('trilha-progress-ring-1')), findsNothing);
  });

  testWidgets('done node renders a full ring and locked node renders none',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump(_withProgress(1, 3)));
    await tester.pumpAndSettle();

    final Finder ringFinder = find.byKey(const Key('trilha-progress-ring-0'));
    expect(ringFinder, findsOneWidget);
    final ProgressRing ring = tester.widget<ProgressRing>(ringFinder);
    expect(ring.value, ring.total);
    expect(find.byKey(const Key('trilha-progress-ring-2')), findsNothing);
  });

  testWidgets('current node hint shows Em andamento when percent > 0',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(_withProgress(1, 3, lessonPercents: <String, int>{'l2': 45})),
    );
    await tester.pumpAndSettle();

    expect(find.text('Em andamento'), findsOneWidget);
    expect(find.text('Não iniciada'), findsNothing);
  });

  testWidgets('current node hint stays Não iniciada when percent is 0',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump(_withProgress(1, 3)));
    await tester.pumpAndSettle();

    expect(find.text('Não iniciada'), findsOneWidget);
    expect(find.text('Em andamento'), findsNothing);
  });

  testWidgets(
      'subscribes trackProgressProvider on first build — before detail resolves',
      (WidgetTester tester) async {
    var progressSubscribed = false;
    final Completer<TrackDetail> detailCompleter = Completer<TrackDetail>();

    await tester.pumpWidget(
      _pump(<Override>[
        trackDetailProvider(_trackId).overrideWith(
          (Ref ref) => detailCompleter.future,
        ),
        trackProgressProvider(_trackId).overrideWith((Ref ref) async {
          progressSubscribed = true;
          return const TrackProgress(
            completedLessons: 1,
            totalLessons: 3,
            lessonPercents: <String, int>{},
          );
        }),
      ]),
    );

    await tester.pump();

    expect(progressSubscribed, isTrue,
        reason: 'trackProgressProvider must be subscribed on the first build, '
            'before trackDetailProvider resolves');
  });

  testWidgets('two done nodes render full rings and the current node its own',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _pump(_withProgress(2, 3, lessonPercents: <String, int>{'l3': 30})),
    );
    await tester.pumpAndSettle();

    final ProgressRing firstDone = tester
        .widget<ProgressRing>(find.byKey(const Key('trilha-progress-ring-0')));
    final ProgressRing secondDone = tester
        .widget<ProgressRing>(find.byKey(const Key('trilha-progress-ring-1')));
    final ProgressRing current = tester
        .widget<ProgressRing>(find.byKey(const Key('trilha-progress-ring-2')));
    expect(firstDone.value, firstDone.total);
    expect(secondDone.value, secondDone.total);
    expect(current.value, 30);
    expect(current.total, 100);
  });

  testWidgets('current node ring at percent 60 paints visibly versus percent 0',
      (WidgetTester tester) async {
    final _TrilhaCapture atZero = await _captureCurrentNode(tester, 0);
    final _TrilhaCapture atSixty = await _captureCurrentNode(tester, 60);

    final int differing = _differingPixelsAroundNode(atZero, atSixty);
    expect(
      differing,
      greaterThan(_minimumDifferingPixels),
      reason: 'the progress ring must visibly overdraw around the current '
          'node; only $differing pixels differ between percent 0 and 60',
    );
  });
}
