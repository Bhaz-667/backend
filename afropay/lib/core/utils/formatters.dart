import 'package:intl/intl.dart';

/// Parse un nombre JSON qui peut être un `num` ou une `String` (BigDecimal Java).
double? parseDecimal(dynamic value) {
  if (value == null) return null;
  if (value is num) return value.toDouble();
  if (value is String) {
    final trimmed = value.trim().replaceAll(',', '.');
    if (trimmed.isEmpty) return null;
    return double.tryParse(trimmed);
  }
  return null;
}

int? parseIntValue(dynamic value) {
  if (value == null) return null;
  if (value is int) return value;
  if (value is num) return value.toInt();
  if (value is String) {
    final trimmed = value.trim();
    if (trimmed.isEmpty) return null;
    return int.tryParse(trimmed) ?? double.tryParse(trimmed)?.toInt();
  }
  return null;
}

bool? parseBoolValue(dynamic value) {
  if (value == null) return null;
  if (value is bool) return value;
  if (value is String) {
    if (value.toLowerCase() == 'true') return true;
    if (value.toLowerCase() == 'false') return false;
  }
  return null;
}

DateTime? parseDateValue(dynamic value) {
  if (value == null) return null;
  if (value is String) {
    if (value.trim().isEmpty) return null;
    return DateTime.tryParse(value.trim());
  }
  return null;
}

String formatFcfa(num? value, {String locale = 'fr'}) {
  if (value == null) return '—';
  final number = value is double && value == value.roundToDouble()
      ? value.round()
      : value;
  final formatter = NumberFormat.decimalPattern(locale);
  return '${formatter.format(number)} FCFA';
}

String formatDecimalValue(
  num? value, {
  String locale = 'fr',
  int minFraction = 0,
  int maxFraction = 6,
}) {
  if (value == null) return '—';
  final formatter = NumberFormat.decimalPattern(locale)
    ..minimumFractionDigits = minFraction
    ..maximumFractionDigits = maxFraction;
  return formatter.format(value);
}

String formatUsdt(num? value, {String locale = 'fr'}) {
  if (value == null) return '—';
  return '${formatDecimalValue(value, locale: locale, minFraction: 2, maxFraction: 6)} USDT';
}

String formatRate(num? value, {String locale = 'fr'}) {
  if (value == null) return '—';
  return formatDecimalValue(value, locale: locale, maxFraction: 2);
}

String formatDateTime(DateTime? value) {
  if (value == null) return '—';
  return DateFormat('dd/MM/yyyy HH:mm').format(value.toLocal());
}

/// Normalise un numéro saisi vers le format E.164 (+228...).
///
/// Accepte un numéro local à 8 chiffres, un numéro déjà préfixé par 228, ou
/// un numéro international avec `+` ou `00`.
String normalizePhoneE164(String input, {String defaultCountryCode = '228'}) {
  final trimmed = input.trim();
  if (trimmed.isEmpty) return '';

  final hasPlus = trimmed.startsWith('+');
  final hasDoubleZero = trimmed.startsWith('00');
  final digits = trimmed.replaceAll(RegExp(r'[^0-9]'), '');
  if (digits.isEmpty) return '';

  if (hasPlus) return '+$digits';
  if (hasDoubleZero) return '+${digits.substring(2)}';

  if (digits.startsWith(defaultCountryCode) &&
      digits.length >= defaultCountryCode.length + 8) {
    return '+$digits';
  }

  if (digits.length < 8) return '';
  return '+$defaultCountryCode$digits';
}

bool isValidE164Phone(String value) {
  return RegExp(r'^\+[1-9]\d{6,14}$').hasMatch(value);
}

String normalizeReferenceInput(String input) {
  return input.replaceAll(RegExp(r'\s+'), '').toUpperCase();
}

bool isValidReferenceFormat(String reference) {
  return RegExp(r'^KAL-[A-Z0-9]{8}$').hasMatch(reference);
}
