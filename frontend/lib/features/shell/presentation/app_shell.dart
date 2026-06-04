import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/mate_bottom_nav.dart';

class AppShell extends StatelessWidget {
  const AppShell({required this.navigationShell, super.key});

  final StatefulNavigationShell navigationShell;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: MateColors.cream,
      body: navigationShell,
      bottomNavigationBar: MateBottomNav(
        currentIndex: navigationShell.currentIndex,
        onTap: _onTap,
      ),
    );
  }

  void _onTap(int index) {
    navigationShell.goBranch(
      index,
      initialLocation: index == navigationShell.currentIndex,
    );
  }
}
