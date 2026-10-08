import 'error_reporter.dart';

class NoOpErrorReporter implements ErrorReporter {
  const NoOpErrorReporter();

  @override
  void report(Object error, StackTrace stackTrace) {}
}
