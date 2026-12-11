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
          if (s['usageAccess'] != true && (s['sdkInt'] as int) >= 33) _restrictedSettingsCard(),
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

  /// Apps instalados fora da Play Store caem em "configurações restritas" (Android 13+):
  /// o sistema mostra "Acesso negado ao app" ao tentar ativar Acesso ao uso / Sobreposição.
  Widget _restrictedSettingsCard() => Card(
        color: Colors.amber.shade50,
        child: Padding(
          padding: const EdgeInsets.all(12),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            const Text('Apareceu "Acesso negado ao app"?', style: TextStyle(fontWeight: FontWeight.bold)),
            const SizedBox(height: 6),
            const Text('O Android bloqueia essa permissão em apps instalados fora da Play Store. Para liberar:\n'
                '1. Tente ativar "Acesso ao uso" uma vez (o aviso precisa aparecer antes).\n'
                '2. Toque em "Abrir informações do app" abaixo.\n'
                '3. Toque nos três pontos (⋮) no canto superior direito.\n'
                '4. Escolha "Permitir configurações restritas" e confirme com PIN/digital.\n'
                '5. Volte aqui e toque em "Conceder" no Acesso ao uso.'),
            const SizedBox(height: 8),
            OutlinedButton(onPressed: NativeBridge.openAppDetails, child: const Text('Abrir informações do app')),
          ]),
        ),
      );

  Widget _tile(String title, String sub, bool ok, Future<void> Function() action) => Card(
        child: ListTile(
          leading: Icon(ok ? Icons.check_circle : Icons.error, color: ok ? Colors.green : Colors.red),
          title: Text(title),
          subtitle: Text(sub),
          trailing: ok ? null : FilledButton(onPressed: action, child: const Text('Conceder')),
        ),
      );
}
