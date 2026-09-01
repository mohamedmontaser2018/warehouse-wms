/// Mirrors the backend's ErrorResponse shape (com.wms.exception.ErrorResponse)
/// so the app can surface the real backend rejection reason (e.g. a
/// capacity-exceeded guard trip, an over-putaway rejection, an insufficient
/// stock error) instead of a generic "something went wrong".
class ApiException implements Exception {
  final int statusCode;
  final String message;
  final String? errorCode;

  ApiException({required this.statusCode, required this.message, this.errorCode});

  @override
  String toString() => message;
}
