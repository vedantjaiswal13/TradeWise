// Smoke tests for Indian currency formatting; executed by flutter test.
import 'package:flutter_test/flutter_test.dart';
import 'package:tradewise/core/utils/inr_format.dart';

void main() {
  test('InrFormat formats lakhs and crores in Indian numbering system', () {
    expect(InrFormat.currency(1000000), '₹10,00,000.00');
    expect(InrFormat.currency(24150.5), '₹24,150.50');
    expect(InrFormat.signedPercent(3.06), '+3.06%');
  });
}
