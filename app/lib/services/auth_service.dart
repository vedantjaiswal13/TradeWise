// Handles authentication, Google Sign-In, profile fetch, and account reset against the backend; called by AuthController.
import 'package:google_sign_in/google_sign_in.dart';
import '../core/config/env.dart';
import '../models/user.dart';
import 'api_client.dart';
import 'token_storage.dart';

class AuthService {
  final ApiClient _api;
  final TokenStorage _tokenStorage;

  AuthService(this._api, this._tokenStorage);

  Future<User> signup(String email, String password, String fullName) async {
    final data = await _api.post('/api/auth/signup', {
      'email': email,
      'password': password,
      'fullName': fullName,
    }) as Map<String, dynamic>;
    await _saveAuthTokens(data);
    return User.fromJson(data['user'] as Map<String, dynamic>);
  }

  Future<User> loginWithEmail(String email, String password) async {
    final data = await _api.post('/api/auth/login', {
      'email': email,
      'password': password,
    }) as Map<String, dynamic>;
    await _saveAuthTokens(data);
    return User.fromJson(data['user'] as Map<String, dynamic>);
  }

  Future<User> loginWithGoogle() async {
    final googleSignIn = GoogleSignIn(
      serverClientId: Env.googleServerClientId.isEmpty ? null : Env.googleServerClientId,
      scopes: const ['email', 'profile'],
    );
    final account = await googleSignIn.signIn();
    if (account == null) {
      throw const ApiException(400, 'CANCELLED', 'Google Sign-In was cancelled');
    }
    final auth = await account.authentication;
    final idToken = auth.idToken;
    if (idToken == null || idToken.isEmpty) {
      throw const ApiException(400, 'NO_ID_TOKEN', 'Google ID token not available');
    }
    final data = await _api.post('/api/auth/google', {'idToken': idToken}) as Map<String, dynamic>;
    await _saveAuthTokens(data);
    return User.fromJson(data['user'] as Map<String, dynamic>);
  }

  Future<User?> tryRestoreSession() async {
    final token = await _tokenStorage.getAccessToken();
    if (token == null || token.isEmpty) return null;
    try {
      final data = await _api.get('/api/user/me') as Map<String, dynamic>;
      return User.fromJson(data);
    } catch (_) {
      await _tokenStorage.clear();
      return null;
    }
  }

  Future<void> resetAccount() async {
    await _api.post('/api/user/reset-account');
  }

  Future<void> logout() async {
    await _tokenStorage.clear();
  }

  Future<void> _saveAuthTokens(Map<String, dynamic> data) async {
    await _tokenStorage.saveTokens(
      data['accessToken'] as String,
      data['refreshToken'] as String,
    );
  }
}
