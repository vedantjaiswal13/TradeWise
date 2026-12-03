// Plain data model for authenticated user profile; parsed by AuthService and held by AuthController.
class User {
  final int id;
  final String email;
  final String fullName;
  final String? avatarUrl;
  final String authProvider;

  const User({
    required this.id,
    required this.email,
    required this.fullName,
    this.avatarUrl,
    required this.authProvider,
  });

  factory User.fromJson(Map<String, dynamic> json) {
    return User(
      id: (json['id'] as num).toInt(),
      email: json['email'] as String,
      fullName: json['fullName'] as String,
      avatarUrl: json['avatarUrl'] as String?,
      authProvider: json['authProvider'] as String,
    );
  }

  Map<String, dynamic> toJson() => {
        'id': id,
        'email': email,
        'fullName': fullName,
        'avatarUrl': avatarUrl,
        'authProvider': authProvider,
      };
}
