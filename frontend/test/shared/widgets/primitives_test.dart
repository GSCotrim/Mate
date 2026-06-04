import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/core/theme/mate_colors.dart';
import 'package:mate/shared/widgets/mate_badge.dart';
import 'package:mate/shared/widgets/mate_bottom_nav.dart';
import 'package:mate/shared/widgets/mate_progress_bar.dart';
import 'package:mate/shared/widgets/monogram_chip.dart';
import 'package:mate/shared/widgets/progress_ring.dart';
import 'package:mate/shared/widgets/wave_edge.dart';

Widget _host(Widget child) {
  return MaterialApp(
    theme: buildMateTheme(),
    home: Scaffold(body: Center(child: child)),
  );
}

void main() {
  testWidgets('MateBadge renders the in-progress label uppercased',
      (WidgetTester tester) async {
    await tester.pumpWidget(_host(const MateBadge.inProgress()));
    expect(find.text('EM ANDAMENTO'), findsOneWidget);
  });

  testWidgets('MateBadge renders the not-started label uppercased',
      (WidgetTester tester) async {
    await tester.pumpWidget(_host(const MateBadge.notStarted()));
    expect(find.text('NÃO INICIADA'), findsOneWidget);
  });

  testWidgets('MateProgressBar renders a clamped LinearProgressIndicator',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _host(const SizedBox(width: 200, child: MateProgressBar(value: 3, total: 8))),
    );
    final LinearProgressIndicator bar =
        tester.widget(find.byType(LinearProgressIndicator));
    expect(bar.value, closeTo(3 / 8, 0.001));
  });

  testWidgets('MonogramRing shows the subject letter',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _host(
        const MonogramRing(
          letter: 'Q',
          color: MateColors.terracotta,
          value: 3,
          total: 8,
        ),
      ),
    );
    expect(find.text('Q'), findsOneWidget);
  });

  testWidgets('MonogramChip shows the subject letter',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      _host(const MonogramChip(letter: 'M', color: MateColors.brandGreen)),
    );
    expect(find.text('M'), findsOneWidget);
  });

  testWidgets('WaveEdge paints without error', (WidgetTester tester) async {
    await tester.pumpWidget(_host(const SizedBox(width: 200, child: WaveEdge())));
    expect(find.byType(WaveEdge), findsOneWidget);
  });

  testWidgets('MateBottomNav reports taps and marks the active tab',
      (WidgetTester tester) async {
    int tapped = -1;
    await tester.pumpWidget(
      _host(
        MateBottomNav(currentIndex: 0, onTap: (int index) => tapped = index),
      ),
    );

    expect(find.byKey(const Key('nav-tab-aprender')), findsOneWidget);
    expect(find.byKey(const Key('nav-tab-perfil')), findsOneWidget);

    await tester.tap(find.byKey(const Key('nav-tab-ofensiva')));
    expect(tapped, 2);
  });
}
