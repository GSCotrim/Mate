import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import 'core/auth/auth_controller.dart';
import 'core/router/app_router.dart';
import 'core/theme/app_theme.dart';

class MateApp extends ConsumerStatefulWidget {
  const MateApp({super.key});

  @override
  ConsumerState<MateApp> createState() => _MateAppState();
}

class _MateAppState extends ConsumerState<MateApp> {
  @override
  void initState() {
    super.initState();
    Future<void>.microtask(
      () => ref.read(authControllerProvider.notifier).init(),
    );
  }

  @override
  Widget build(BuildContext context) {
    final GoRouter router = ref.watch(appRouterProvider);
    return MaterialApp.router(
      title: 'Mate',
      debugShowCheckedModeBanner: false,
      theme: buildMateTheme(),
      routerConfig: router,
    );
  }
}
