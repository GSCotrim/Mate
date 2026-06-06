import 'package:flutter/foundation.dart';

@immutable
class UserProfile {
  const UserProfile({
    required this.name,
    required this.email,
  });

  factory UserProfile.fromJson(Map<String, dynamic> json) {
    return UserProfile(
      name: json['name'] as String,
      email: json['email'] as String,
    );
  }

  final String name;
  final String email;

  @override
  bool operator ==(Object other) {
    return other is UserProfile && other.name == name && other.email == email;
  }

  @override
  int get hashCode => Object.hash(name, email);
}
