import 'demo_flag.dart';

const String kSentryDsn = String.fromEnvironment('SENTRY_DSN');
const bool kSentryEnabled = kSentryDsn != '' && !kDemo;
