sealed class ApiException implements Exception {
  const ApiException(this.message);

  final String message;

  @override
  String toString() => '$runtimeType: $message';
}

class NetworkException extends ApiException {
  const NetworkException([
    super.message = 'Network request failed.',
  ]);
}

class BadRequestException extends ApiException {
  const BadRequestException([
    super.message = 'Bad request.',
  ]);
}

class UnauthorizedException extends ApiException {
  const UnauthorizedException([
    super.message = 'Unauthorized.',
  ]);
}

class NotFoundException extends ApiException {
  const NotFoundException([
    super.message = 'Resource not found.',
  ]);
}

class ServerException extends ApiException {
  const ServerException([
    super.message = 'Server error.',
  ]);
}
