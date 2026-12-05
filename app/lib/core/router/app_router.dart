// GoRouter configuration with auth-aware redirects; watched by app.dart.
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../controllers/auth_controller.dart';
import '../../views/screens/account_screen.dart';
import '../../views/screens/backtest_screen.dart';
import '../../views/screens/email_login_screen.dart';
import '../../views/screens/home_screen.dart';
import '../../views/screens/insights_screen.dart';
import '../../views/screens/login_screen.dart';
import '../../views/screens/market_screen.dart';
import '../../views/screens/orders_screen.dart';
import '../../views/screens/stock_detail_screen.dart';
import '../../views/screens/watchlist_screen.dart';

final appRouterProvider = Provider<GoRouter>((ref) {
  final authState = ref.watch(authControllerProvider);

  return GoRouter(
    initialLocation: '/login',
    redirect: (context, state) {
      if (!authState.initialized) return null;
      final loggedIn = authState.user != null;
      final onAuthRoute = state.matchedLocation == '/login' || state.matchedLocation == '/email-login';

      if (!loggedIn && !onAuthRoute) return '/login';
      if (loggedIn && onAuthRoute) return '/home';
      return null;
    },
    routes: [
      GoRoute(path: '/login', builder: (_, __) => const LoginScreen()),
      GoRoute(path: '/email-login', builder: (_, __) => const EmailLoginScreen()),
      GoRoute(path: '/home', builder: (_, __) => const HomeScreen()),
      GoRoute(path: '/market', builder: (_, __) => const MarketScreen()),
      GoRoute(
        path: '/stock/:symbol',
        builder: (_, state) => StockDetailScreen(symbol: state.pathParameters['symbol']!),
      ),
      GoRoute(path: '/orders', builder: (_, __) => const OrdersScreen()),
      GoRoute(path: '/watchlist', builder: (_, __) => const WatchlistScreen()),
      GoRoute(path: '/insights', builder: (_, __) => const InsightsScreen()),
      GoRoute(path: '/backtest', builder: (_, __) => const BacktestScreen()),
      GoRoute(path: '/account', builder: (_, __) => const AccountScreen()),
    ],
  );
});
