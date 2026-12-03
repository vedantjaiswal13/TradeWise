// Build-time environment configuration for dev and prod flavors; read by ApiClient and WsClient.
class Env {
  Env._();

  static const String flavor = String.fromEnvironment('FLAVOR', defaultValue: 'dev');

  static const String _customBaseUrl = String.fromEnvironment('API_BASE_URL', defaultValue: '');

  static String get apiBaseUrl {
    final url = _customBaseUrl.isNotEmpty
        ? _customBaseUrl
        : (flavor == 'prod'
            ? 'https://tradewise-i1pc.onrender.com'
            : 'http://10.0.2.2:8080');
    return url.endsWith('/') ? url.substring(0, url.length - 1) : url;
  }

  static String get wsBaseUrl {
    final uri = Uri.parse(apiBaseUrl);
    final wsScheme = uri.scheme == 'https' ? 'wss' : 'ws';
    final portPart = uri.hasPort ? ':${uri.port}' : '';
    return '$wsScheme://${uri.host}$portPart/ws/prices';
  }

  static const String googleServerClientId = String.fromEnvironment(
    'GOOGLE_SERVER_CLIENT_ID',
    defaultValue: '690329541908-o8nhlckpsfd2ima1ujhqe3oaraq42vad.apps.googleusercontent.com',
  );
}
