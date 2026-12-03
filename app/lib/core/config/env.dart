// Build-time environment configuration for dev and prod flavors; read by ApiClient and WsClient.
class Env {
  Env._();

  static const String flavor = String.fromEnvironment('FLAVOR', defaultValue: 'dev');

  static const String _customBaseUrl = String.fromEnvironment('API_BASE_URL', defaultValue: '');

  static String get apiBaseUrl {
    if (_customBaseUrl.isNotEmpty) {
      return _customBaseUrl;
    }
    return flavor == 'prod'
        ? 'https://tradewise-backend-production.up.railway.app'
        : 'http://10.0.2.2:8080';
  }

  static String get wsBaseUrl {
    final uri = Uri.parse(apiBaseUrl);
    final wsScheme = uri.scheme == 'https' ? 'wss' : 'ws';
    final portPart = uri.hasPort ? ':${uri.port}' : '';
    return '$wsScheme://${uri.host}$portPart/ws/prices';
  }

  static const String googleServerClientId = String.fromEnvironment(
    'GOOGLE_SERVER_CLIENT_ID',
    defaultValue: '690329541908-s3adh7n0jkalhd48v52t7qb4pa12krsl.apps.googleusercontent.com',
  );
}
