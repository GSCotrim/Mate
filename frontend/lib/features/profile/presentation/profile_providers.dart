import 'package:flutter_riverpod/flutter_riverpod.dart';

final Provider<String> userDisplayNameProvider =
    Provider<String>((Ref ref) => 'Estudante');

final Provider<String?> userEmailProvider =
    Provider<String?>((Ref ref) => null);

final Provider<String?> userOrganizationProvider =
    Provider<String?>((Ref ref) => null);
