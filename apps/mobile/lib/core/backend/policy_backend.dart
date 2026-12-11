import '../native/native_bridge.dart';

/// Contrato do backend centralizado (fonte única de verdade das regras da família).
/// Ainda sem provedor definido (Firebase descartado por ora). A FASE 0 usa
/// [LocalPolicyBackend], que grava direto no aparelho.
abstract class PolicyBackend {
  Future<void> saveRule(AppRule rule);
  Future<void> deleteRule(String packageName);

  /// Resultado reportado pelo dispositivo da criança (aplicado ou não).
  Future<Map<String, dynamic>> deviceStatus();
}

class LocalPolicyBackend implements PolicyBackend {
  @override
  Future<void> saveRule(AppRule rule) => NativeBridge.setRule(rule);

  @override
  Future<void> deleteRule(String packageName) => NativeBridge.removeRule(packageName);

  @override
  Future<Map<String, dynamic>> deviceStatus() => NativeBridge.enforcementStatus();
}
