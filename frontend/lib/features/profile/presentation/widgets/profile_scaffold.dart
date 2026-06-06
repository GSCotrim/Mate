import 'package:flutter/material.dart';

import '../../../../core/theme/mate_colors.dart';

class ProfileScaffold extends StatelessWidget {
  const ProfileScaffold({
    required this.title,
    required this.child,
    this.ambient,
    super.key,
  });

  final String title;
  final Widget child;
  final Widget? ambient;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: MateColors.cream,
      appBar: AppBar(
        backgroundColor: MateColors.cream,
        titleSpacing: 0,
        title: Text(
          title,
          style: Theme.of(context).textTheme.titleLarge,
        ),
      ),
      body: Stack(
        children: <Widget>[
          if (ambient != null) ambient!,
          SafeArea(
            top: false,
            left: false,
            right: false,
            child: child,
          ),
        ],
      ),
    );
  }
}
