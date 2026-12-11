
import 'package:flutter/services.dart';

/// Ponte para o módulo nativo. No Android fala com /native/android (Kotlin).
/// iOS terá implementação própria (FamilyControls) — não equivalente.
class NativeBridge {
  static const _ch = MethodChannel('parental_control/native');

  static Future<Map<String, dynamic>> permissionStatus() async =>
      Map<String, dynamic>.from(await _ch.invokeMethod('getPermissionStatus'));

  static Future<void> openUsageAccessSettings() => _ch.invokeMethod('openUsageAccessSettings');
  static Future<void> openAppDetails() => _ch.invokeMethod('openAppDetails');
  static Future<void> openOverlaySettings() => _ch.invokeMethod('openOverlaySettings');
  static Future<void> requestNotifications() => _ch.invokeMethod('requestNotifications');
  static Future<void> requestIgnoreBatteryOptimizations() =>
      _ch.invokeMethod('requestIgnoreBatteryOptimizations');

  static Future<List<InstalledApp>> installedApps() async {
    final list = await _ch.invokeListMethod<Map>('getInstalledApps', {'withIcons': true}) ?? [];
    return list.map(InstalledApp.fromMap).toList();
  }

  /// `system`: estatísticas do Android. `recorded`: tempo registrado pelo próprio serviço.
  static Future<UsageToday> todayUsage() async {
    final m = Map<String, dynamic>.from(await _ch.invokeMethod('getTodayUsage'));
    Map<String, int> conv(dynamic x) =>
        Map<String, dynamic>.from(x as Map).map((k, v) => MapEntry(k, (v as num).toInt()));
    return UsageToday(conv(m['system']), conv(m['recorded']));
  }

  static Future<Map<String, dynamic>> policy() async =>
      Map<String, dynamic>.from(await _ch.invokeMethod('getPolicy'));

  static Future<int> setRule(AppRule rule) async =>
      (await _ch.invokeMethod<num>('setRule', rule.toMap()))!.toInt();

  static Future<int> removeRule(String pkg) async =>
      (await _ch.invokeMethod<num>('removeRule', {'packageName': pkg}))!.toInt();

  static Future<Map<String, dynamic>> applyPolicy(int version, List<AppRule> rules) async =>
      Map<String, dynamic>.from(await _ch.invokeMethod('applyPolicy', {
        'version': version,
        'rules': rules.map((r) => r.toMap()).toList(),
      }));

  static Future<void> startEnforcement() => _ch.invokeMethod('startEnforcement');
  static Future<void> stopEnforcement() => _ch.invokeMethod('stopEnforcement');

  static Future<Map<String, dynamic>> enforcementStatus() async =>
      Map<String, dynamic>.from(await _ch.invokeMethod('getEnforcementStatus'));
}

class InstalledApp {
  final String packageName;
  final String label;
  final Uint8List? icon;
  InstalledApp(this.packageName, this.label, this.icon);
  factory InstalledApp.fromMap(Map m) =>
      InstalledApp(m['packageName'] as String, m['label'] as String, m['icon'] as Uint8List?);
}

class UsageToday {
  final Map<String, int> system;
  final Map<String, int> recorded;
  UsageToday(this.system, this.recorded);
}

class AppRule {
  final String packageName;
  final int? dailyLimitMinutes;
  final String? blockStart;
  final String? blockEnd;
  final bool alwaysBlocked;

  const AppRule({
    required this.packageName,
    this.dailyLimitMinutes,
    this.blockStart,
    this.blockEnd,
    this.alwaysBlocked = false,
  });

  factory AppRule.fromMap(Map m) => AppRule(
        packageName: m['packageName'] as String,
        dailyLimitMinutes: (m['dailyLimitMinutes'] as num?)?.toInt(),
        blockStart: m['blockStart'] as String?,
        blockEnd: m['blockEnd'] as String?,
        alwaysBlocked: m['alwaysBlocked'] as bool? ?? false,
      );

  Map<String, dynamic> toMap() => {
        'packageName': packageName,
        'dailyLimitMinutes': dailyLimitMinutes,
        'blockStart': blockStart,
        'blockEnd': blockEnd,
        'alwaysBlocked': alwaysBlocked,
      };
}

String formatDuration(int ms) {
  final m = ms ~/ 60000;
  if (m < 60) return '$m min';
  return '${m ~/ 60}h ${m % 60}min';
}
