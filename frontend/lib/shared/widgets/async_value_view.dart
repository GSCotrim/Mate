import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'error_retry.dart';
import 'loading.dart';

class AsyncValueView<T> extends StatelessWidget {
  const AsyncValueView({
    required this.value,
    required this.onRetry,
    required this.data,
    this.isEmpty,
    this.empty,
    super.key,
  });

  final AsyncValue<T> value;
  final VoidCallback onRetry;
  final Widget Function(T data) data;
  final bool Function(T data)? isEmpty;
  final Widget Function()? empty;

  @override
  Widget build(BuildContext context) {
    return value.when(
      loading: () => const Loading(),
      error: (Object error, StackTrace _) => ErrorRetry(onRetry: onRetry),
      data: (T resolved) {
        if (isEmpty != null && empty != null && isEmpty!(resolved)) {
          return empty!();
        }
        return data(resolved);
      },
    );
  }
}
