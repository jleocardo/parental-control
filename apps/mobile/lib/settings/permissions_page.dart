import 'package:flutter/material.dart';

import '../core/native/native_bridge.dart';

class PermissionsPage extends StatefulWidget {
  const PermissionsPage({super.key});
  @override
  State<PermissionsPage> createState() => _PermissionsPageState();
}

class _PermissionsPageState extends State<PermissionsPage> with WidgetsBindingObserver {
  Map<String, dynamic>? _s;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _load();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) _load();
  }

  Future<void> _load() async {
    final s = await NativeBridge.permissionStatus();
    if (mounted) setState(() => _s = s);
  }

  @override
  Widget build(BuildContext context) {
    final s = _s;
    if (s == null) return const Center(child: CircularProgressIndicator());
    return RefreshIndicator(
      onRefresh: _load,
      child: ListView(
        padding: const EdgeInsets.all(12),
        children: [
          Text('${s['manufacturer']} ${s['model']} • Android SDK ${s['sdkInt']}',
              style: Theme.of(context).textTheme.bodySmall),
          const SizedBox(height: 8),
          _tile('Acesso ao uso', 'Ler estatísticas e identificar o app ativo. Obrigatória.',
              s['usageAccess'] == true, NativeBridge.openUsageAccessSettings),
          _tile('Sobrepor a outros apps', 'Exibir a tela de bloqueio sobre o app restrito. Obrigatória para restringir.',
              s['overlay'] == true, NativeBridge.openOverlaySettings),
          _tile('Notificações', 'Notificação fixa do serviço de controle.',
              s['notifications'] == true, NativeBridge.requestNotifications),
          _tile('Ignorar otimização de bateria', 'Evita que o sistema mate o serviço. Recomendada.',
              s['batteryOptimizationIgnored'] == true, NativeBridge.requestIgnoreBatteryOptimizations),
          ListTile(
            leading: Icon(s['deviceOwner'] == true ? Icons.verified : Icons.info_outline),
            title: const Text('Device Owner'),
            subtitle: Text(s['deviceOwner'] == true
                ? 'Ativo: apps são suspensos pelo próprio sistema.'
                : 'Inativo (normal). Exige provisionamento dedicado; não é necessário para a prova.'),
          ),
        ],
      ),
    );
  }

  Widget _tile(String title, String sub, bool ok, Future<void> Function() action) => Card(
        child: ListTile(
          leading: Icon(ok ? Icons.check_circle : Icons.error, color: ok ? Colors.green : Colors.red),
          title: Text(title),
          subtitle: Text(sub),
          trailing: ok ? null : FilledButton(onPressed: action, child: const Text('Conceder')),
        ),
      );
}
