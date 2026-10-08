import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mate/core/observability/error_reporter.dart';
import 'package:mate/core/observability/no_op_error_reporter.dart';

void main() {
  group('errorReporterProvider', () {
    test('resolves to NoOpErrorReporter in the test environment', () {
      final ProviderContainer container = ProviderContainer();
      addTearDown(container.dispose);

      final ErrorReporter reporter = container.read(errorReporterProvider);

      expect(reporter, isA<NoOpErrorReporter>());
    });
  });

  group('NoOpErrorReporter', () {
    test('report completes without throwing', () {
      const NoOpErrorReporter reporter = NoOpErrorReporter();

      expect(
        () => reporter.report(StateError('boom'), StackTrace.current),
        returnsNormally,
      );
    });
  });
}
