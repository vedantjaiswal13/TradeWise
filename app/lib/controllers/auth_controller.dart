// Riverpod Notifier managing authentication state and core service providers; observed by router and auth screens.
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../models/user.dart';
import '../services/api_client.dart';
import '../services/auth_service.dart';
import '../services/order_service.dart';
import '../services/portfolio_service.dart';
import '../services/stock_service.dart';
import '../services/token_storage.dart';
import '../services/ws_client.dart';

final tokenStorageProvider = Provider<TokenStorage>((ref) => TokenStorage());

final apiClientProvider = Provider<ApiClient>(
  (ref) => ApiClient(ref.watch(tokenStorageProvider)),
);

final wsClientProvider = Provider<WsClient>((ref) {
  final client = WsClient();
  ref.onDispose(client.dispose);
  return client;
});

final authServiceProvider = Provider<AuthService>(
  (ref) => AuthService(ref.watch(apiClientProvider), ref.watch(tokenStorageProvider)),
);

final stockServiceProvider = Provider<StockService>(
  (ref) => StockService(ref.watch(apiClientProvider)),
);

final orderServiceProvider = Provider<OrderService>(
  (ref) => OrderService(ref.watch(apiClientProvider)),
);

final portfolioServiceProvider = Provider<PortfolioService>(
  (ref) => PortfolioService(ref.watch(apiClientProvider)),
);

class AuthState {
  final User? user;
  final bool isLoading;
  final bool initialized;
  final String? error;

  const AuthState({
    this.user,
    this.isLoading = false,
    this.initialized = false,
    this.error,
  });

  AuthState copyWith({
    User? user,
    bool clearUser = false,
    bool? isLoading,
    bool? initialized,
    String? error,
  }) {
    return AuthState(
      user: clearUser ? null : (user ?? this.user),
      isLoading: isLoading ?? this.isLoading,
      initialized: initialized ?? this.initialized,
      error: error,
    );
  }
}

class AuthController extends StateNotifier<AuthState> {
  final AuthService _authService;

  AuthController(this._authService) : super(const AuthState()) {
    restoreSession();
  }

  Future<void> restoreSession() async {
    final user = await _authService.tryRestoreSession();
    state = state.copyWith(user: user, clearUser: user == null, initialized: true);
  }

  Future<bool> loginWithEmail(String email, String password) async {
    state = state.copyWith(isLoading: true, error: null);
    try {
      final user = await _authService.loginWithEmail(email, password);
      state = state.copyWith(user: user, isLoading: false, initialized: true);
      return true;
    } catch (e) {
      state = state.copyWith(isLoading: false, error: e.toString());
      return false;
    }
  }

  Future<bool> signup(String email, String password, String fullName) async {
    state = state.copyWith(isLoading: true, error: null);
    try {
      final user = await _authService.signup(email, password, fullName);
      state = state.copyWith(user: user, isLoading: false, initialized: true);
      return true;
    } catch (e) {
      state = state.copyWith(isLoading: false, error: e.toString());
      return false;
    }
  }

  Future<bool> loginWithGoogle() async {
    state = state.copyWith(isLoading: true, error: null);
    try {
      final user = await _authService.loginWithGoogle();
      state = state.copyWith(user: user, isLoading: false, initialized: true);
      return true;
    } catch (e) {
      state = state.copyWith(isLoading: false, error: e.toString());
      return false;
    }
  }

  Future<void> resetAccount() async {
    state = state.copyWith(isLoading: true, error: null);
    try {
      await _authService.resetAccount();
      state = state.copyWith(isLoading: false);
    } catch (e) {
      state = state.copyWith(isLoading: false, error: e.toString());
    }
  }

  Future<void> logout() async {
    await _authService.logout();
    state = const AuthState(initialized: true);
  }
}

final authControllerProvider = StateNotifierProvider<AuthController, AuthState>(
  (ref) => AuthController(ref.watch(authServiceProvider)),
);
