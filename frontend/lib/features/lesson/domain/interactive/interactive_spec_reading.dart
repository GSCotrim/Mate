import 'interactive_spec.dart';

class InteractiveSpecReading {
  const InteractiveSpecReading.parsed(InteractiveSpec this.spec)
      : isRecognised = true;

  const InteractiveSpecReading.malformed()
      : spec = null,
        isRecognised = true;

  const InteractiveSpecReading.unrecognised()
      : spec = null,
        isRecognised = false;

  final InteractiveSpec? spec;
  final bool isRecognised;
}
