import 'package:flutter/material.dart';

import '../../core/theme/mate_colors.dart';

class Loading extends StatelessWidget {
  const Loading({super.key});

  @override
  Widget build(BuildContext context) {
    return const Center(
      key: Key('loading'),
      child: CircularProgressIndicator(
        strokeWidth: 3,
        valueColor: AlwaysStoppedAnimation<Color>(MateColors.brandGreen),
      ),
    );
  }
}
