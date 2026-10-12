import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../config/sentry_flag.dart';
import 'no_op_error_reporter.dart';
import 'sentry_error_reporter.dart';

abstract class ErrorReporter {
  void report(Object error, StackTrace stackTrace);
}

final Provider<ErrorReporter> errorReporterProvider = Provider<ErrorReporter>(
  (Ref ref) =>
      kSentryEnabled ? const SentryErrorReporter() : const NoOpErrorReporter(),
);
