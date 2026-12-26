import 'package:flutter_test/flutter_test.dart';
import 'package:kalos_app/core/models/api_models.dart';
import 'package:kalos_app/core/utils/formatters.dart';

void main() {
  group('Parsing tolérant des DTOs', () {
    test('parseDecimal accepte num et String', () {
      expect(parseDecimal(12), 12.0);
      expect(parseDecimal(12.5), 12.5);
      expect(parseDecimal('12.3456'), 12.3456);
      expect(parseDecimal('abc'), isNull);
      expect(parseDecimal(null), isNull);
    });

    test('CryptoNetworkDto tolère les champs absents', () {
      final dto = CryptoNetworkDto.fromJson({
        'networkCode': 'USDT_TRC20',
        'estimatedNetworkFee': '1.2500',
        'isActive': true,
      });
      expect(dto.networkCode, 'USDT_TRC20');
      expect(dto.estimatedNetworkFee, 1.25);
      expect(dto.displayName, isNull);
      expect(dto.isActiveOrDefault, isTrue);
    });
  });

  group('Normalisation des saisies', () {
    test('normalizePhoneE164 convertit un numéro local', () {
      expect(normalizePhoneE164('90 12 34 56'), '+22890123456');
      expect(normalizePhoneE164('+22890123456'), '+22890123456');
      expect(normalizePhoneE164('22890123456'), '+22890123456');
      expect(isValidE164Phone('+22890123456'), isTrue);
      expect(isValidE164Phone('90123456'), isFalse);
    });

    test('normalizeReferenceInput nettoie espaces et casse', () {
      expect(normalizeReferenceInput(' kal-7xj9 K2QM '), 'KAL-7XJ9K2QM');
      expect(isValidReferenceFormat('KAL-7XJ9K2QM'), isTrue);
      expect(isValidReferenceFormat('KAL-123'), isFalse);
    });
  });
}
