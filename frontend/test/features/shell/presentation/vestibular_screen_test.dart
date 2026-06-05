import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/theme/app_theme.dart';
import 'package:mate/features/shell/presentation/vestibular_screen.dart';

Widget _pump() {
  return ProviderScope(
    child: MaterialApp(
      theme: buildMateTheme(),
      home: const VestibularScreen(),
    ),
  );
}

void main() {
  testWidgets('renders the canonical Vestibular content',
      (WidgetTester tester) async {
    await tester.pumpWidget(_pump());
    await tester.pumpAndSettle();

    expect(find.byKey(const Key('vestibular-list')), findsOneWidget);
    expect(find.text('Vestibular'), findsOneWidget);
    expect(find.text('EM BREVE'), findsOneWidget);
    expect(
      find.text('Só exercícios — treine direto para a prova, por exame.'),
      findsOneWidget,
    );
    expect(find.text('ENEM'), findsOneWidget);
    expect(find.text('Fuvest'), findsOneWidget);
    expect(find.text('Unicamp'), findsOneWidget);
    expect(find.text('Mais provas chegando em breve.'), findsOneWidget);
  });
}
