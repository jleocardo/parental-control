import 'package:flutter_test/flutter_test.dart';
import 'package:parental_control/core/native/native_bridge.dart';

void main() {
  test('formatDuration', () {
    expect(formatDuration(5 * 60000), '5 min');
    expect(formatDuration(75 * 60000), '1h 15min');
  });

  test('AppRule round trip', () {
    const r = AppRule(packageName: 'com.google.android.youtube', dailyLimitMinutes: 60, blockStart: '21:00', blockEnd: '07:00');
    final back = AppRule.fromMap(r.toMap());
    expect(back.dailyLimitMinutes, 60);
    expect(back.blockStart, '21:00');
  });
}
