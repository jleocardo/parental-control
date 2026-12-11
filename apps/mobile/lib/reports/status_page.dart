import 'dart:async';

import 'package:flutter/material.dart';

import '../core/native/native_bridge.dart';

/// Estado EFETIVO de aplicação no aparelho (não confundir com regras configuradas).
class StatusPage extends StatefulWidget {
  const StatusPage({super.key});
  @override
  State<StatusPage> createState() => _StatusPageState();
}

class _StatusPageState extends State<StatusPage> {
  Map<String, dynamic>? _s;
  Timer? _timer;
  String? _syncResult;

  @override
  void initState() {
    super.initState();
    _load();
    _timer = Timer.periodic(const Duration(seconds: 2), (_) => _load());
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  Future<void> _load() async {
    final s = await NativeBridge.enforcementStatus();
    if (mounted) setState(() => _s = s);
  }

  String _ts(dynamic ms) {
    if (ms == null) return '—';
    final d = DateTime.fromMillisecondsSinceEpoch((ms as num).toInt());
    String two(int v) => v.toString().padLeft(2, '0');
    return '${two(d.day)}/${two(d.month)} ${two(d.hour)}:${two(d.minute)}:${two(d.second)}';
  }

  /// Teste de idempotência: reaplica a política atual com a mesma versão e com versão+1.
  Future<void> _testSync() async {
    final p = await NativeBridge.policy();
    final v = (p['version'] as num).toInt();
    final rules = (p['rules'] as List).map((r) => AppRule.fromMap(r as Map)).toList();
    final same = await NativeBridge.applyPolicy(v, rules);
    final next = await NativeBridge.applyPolicy(v + 1, rules);
    setState(() => _syncResult =
        'Versão $v reaplicada: ${same['applied'] == true ? 'APLICOU (erro)' : 'ignorada (ok)'}\n'
        'Versão ${v + 1}: ${next['applied'] == true ? 'aplicada (ok)' : 'ignorada (erro)'}');
  }

  @override
  Widget build(BuildContext context) {
    final s = _s;
    if (s == null) return const Center(child: CircularProgressIndicator());
    final running = s['serviceRunning'] == true;
    final now = (s['now'] as num).toInt();
    final hb = (s['lastHeartbeat'] as num?)?.toInt();
    final alive = running && hb != null && now - hb < 5000;
    final mech = s['mechanismAvailable'] as String;
    final effective = alive && mech != 'NONE';

    return ListView(padding: const EdgeInsets.all(12), children: [
      Card(
        color: effective ? Colors.green.shade50 : Colors.red.shade50,
        child: ListTile(
          leading: Icon(effective ? Icons.shield : Icons.shield_outlined, color: effective ? Colors.green : Colors.red),
          title: Text(effective ? 'Restrições ATIVAS neste aparelho' : 'Restrições NÃO estão sendo aplicadas'),
          subtitle: Text(!running
              ? 'Serviço parado.'
              : !alive
                  ? 'Serviço sem sinal recente.'
                  : mech == 'NONE'
                      ? 'Serviço rodando, mas sem mecanismo de restrição (conceda "Sobrepor a outros apps").'
                      : 'Mecanismo: ${mech == 'OVERLAY_INTERCEPT' ? 'interceptação por sobreposição' : 'suspensão pelo sistema (Device Owner)'}'),
        ),
      ),
      Row(children: [
        Expanded(child: FilledButton(onPressed: running ? null : () async { await NativeBridge.startEnforcement(); _load(); }, child: const Text('Iniciar controle'))),
        const SizedBox(width: 8),
        Expanded(child: OutlinedButton(onPressed: running ? () async { await NativeBridge.stopEnforcement(); _load(); } : null, child: const Text('Parar'))),
      ]),
      const Divider(height: 32),
      _row('Último sinal do serviço', _ts(hb)),
      _row('Serviço iniciado em', '${_ts(s['serviceStartedAt'])} (${s['serviceStartOrigin'] ?? '—'})'),
      _row('Último BOOT recebido', _ts(s['lastBootReceivedAt'])),
      _row('Versão da política aplicada', '${s['appliedPolicyVersion'] ?? '—'}'),
      _row('Bloqueios aplicados', '${s['blockCount'] ?? 0}'),
      _row('Último bloqueio', s['lastBlockPackage'] == null ? '—' : '${s['lastBlockPackage']} às ${_ts(s['lastBlockAt'])}\n${s['lastBlockReason']}'),
      _row('Último erro', s['lastError'] == null ? '—' : '${s['lastError']} (${_ts(s['lastErrorAt'])})'),
      const Divider(height: 32),
      OutlinedButton(onPressed: _testSync, child: const Text('Testar sincronização idempotente')),
      if (_syncResult != null) Padding(padding: const EdgeInsets.all(8), child: Text(_syncResult!)),
      const SizedBox(height: 16),
      Text('Teste de reinicialização: inicie o controle, reinicie o celular, desbloqueie a tela '
          'e abra este app. "Serviço iniciado em" deve mostrar origem "boot" logo após o horário do último BOOT.',
          style: Theme.of(context).textTheme.bodySmall),
    ]);
  }

  Widget _row(String k, String v) => Padding(
        padding: const EdgeInsets.symmetric(vertical: 6),
        child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
          SizedBox(width: 170, child: Text(k, style: const TextStyle(fontWeight: FontWeight.w600))),
          Expanded(child: Text(v)),
        ]),
      );
}
