import 'dart:async';

import 'package:sentry_flutter/sentry_flutter.dart';

import 'error_reporter.dart';

class SentryErrorReporter implements ErrorReporter {
  const SentryErrorReporter();

  @override
  void report(Object error, StackTrace stackTrace) {
    unawaited(Sentry.captureException(error, stackTrace: stackTrace));
  }
}
