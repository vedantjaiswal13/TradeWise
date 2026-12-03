// Central HTTP client for all backend API calls with JWT attachment and automatic token refresh; used by all services.
import 'dart:convert';
import 'package:http/http.dart' as http;
import '../core/config/env.dart';
import 'token_storage.dart';

class ApiException implements Exception {
  final int status;
  final String code;
  final String message;

  const ApiException(this.status, this.code, this.message);

  @override
  String toString() => message;
}

class ApiClient {
  final TokenStorage _tokenStorage;
  final http.Client _client;

  ApiClient(this._tokenStorage, [http.Client? client])
      : _client = client ?? http.Client();

  Future<dynamic> get(String path) => _request('GET', path);

  Future<dynamic> post(String path, [Map<String, dynamic>? body]) =>
      _request('POST', path, body: body);

  Future<dynamic> delete(String path) => _request('DELETE', path);

  Future<dynamic> _request(
    String method,
    String path, {
    Map<String, dynamic>? body,
    bool retryOn401 = true,
  }) async {
    final uri = Uri.parse('${Env.apiBaseUrl}$path');
    final token = await _tokenStorage.getAccessToken();
    final headers = <String, String>{
      'Content-Type': 'application/json',
      if (token != null && token.isNotEmpty) 'Authorization': 'Bearer $token',
    };

    final response = await _send(method, uri, headers, body);
    if ((response.statusCode == 401 || response.statusCode == 403) &&
        retryOn401 &&
        !path.startsWith('/api/auth/')) {
      final refreshed = await _tryRefresh();
      if (refreshed) {
        return _request(method, path, body: body, retryOn401: false);
      }
    }

    if (response.statusCode >= 200 && response.statusCode < 300) {
      if (response.body.isEmpty) return null;
      return jsonDecode(response.body);
    }

    throw _parseError(response);
  }

  Future<http.Response> _send(
    String method,
    Uri uri,
    Map<String, String> headers,
    Map<String, dynamic>? body,
  ) {
    final encoded = body != null ? jsonEncode(body) : null;
    return switch (method) {
      'GET' => _client.get(uri, headers: headers),
      'POST' => _client.post(uri, headers: headers, body: encoded),
      'DELETE' => _client.delete(uri, headers: headers),
      _ => throw UnsupportedError('Unsupported HTTP method: $method'),
    };
  }

  Future<bool> _tryRefresh() async {
    final refreshToken = await _tokenStorage.getRefreshToken();
    if (refreshToken == null || refreshToken.isEmpty) return false;
    try {
      final uri = Uri.parse('${Env.apiBaseUrl}/api/auth/refresh');
      final res = await _client.post(
        uri,
        headers: {'Content-Type': 'application/json'},
        body: jsonEncode({'refreshToken': refreshToken}),
      );
      if (res.statusCode == 200) {
        final data = jsonDecode(res.body) as Map<String, dynamic>;
        await _tokenStorage.saveTokens(
          data['accessToken'] as String,
          data['refreshToken'] as String,
        );
        return true;
      }
    } catch (_) {}
    return false;
  }

  ApiException _parseError(http.Response response) {
    try {
      final data = jsonDecode(response.body) as Map<String, dynamic>;
      return ApiException(
        response.statusCode,
        data['code'] as String? ?? 'ERROR',
        data['message'] as String? ?? 'Request failed (${response.statusCode})',
      );
    } catch (_) {
      return ApiException(
        response.statusCode,
        'HTTP_${response.statusCode}',
        'Request failed (${response.statusCode})',
      );
    }
  }
}
