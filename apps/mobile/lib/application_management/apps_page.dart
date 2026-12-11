import 'package:flutter/material.dart';

import '../core/backend/policy_backend.dart';
import '../core/native/native_bridge.dart';

/// Lista apps com estatísticas (sistema x registrado) e regras configuradas.
/// Estatística, regra e estado de bloqueio são mostrados separadamente.
class AppsPage extends StatefulWidget {
  const AppsPage({super.key});
  @override
  State<AppsPage> createState() => _AppsPageState();
}

class _AppsPageState extends State<AppsPage> {
  final PolicyBackend _backend = LocalPolicyBackend();
  List<InstalledApp> _apps = [];
  UsageToday? _usage;
  Map<String, Map> _rules = {};
  String? _error;
  bool _loading = true;
  bool _onlyUsed = false;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final apps = await NativeBridge.installedApps();
      final policy = await NativeBridge.policy();
      UsageToday? usage;
      try {
        usage = await NativeBridge.todayUsage();
        _error = null;
      } catch (_) {
        _error = 'Sem "Acesso ao uso": conceda na aba Permissões para ver estatísticas.';
      }
      final rules = <String, Map>{
        for (final r in (policy['rules'] as List)) (r as Map)['packageName'] as String: r,
      };
      if (!mounted) return;
      setState(() {
        _apps = apps;
        _usage = usage;
        _rules = rules;
        _loading = false;
      });
    } catch (e) {
      if (mounted) setState(() { _error = '$e'; _loading = false; });
    }
  }

  @override
  Widget build(BuildContext context) {
    if (_loading) return const Center(child: CircularProgressIndicator());
    var apps = [..._apps];
    final sys = _usage?.system ?? {};
    final rec = _usage?.recorded ?? {};
    apps.sort((a, b) => (sys[b.packageName] ?? 0).compareTo(sys[a.packageName] ?? 0));
    if (_onlyUsed) apps = apps.where((a) => (sys[a.packageName] ?? 0) > 0 || _rules.containsKey(a.packageName)).toList();

    return RefreshIndicator(
      onRefresh: _load,
      child: ListView.builder(
        itemCount: apps.length + 1,
        itemBuilder: (context, i) {
          if (i == 0) {
            return Column(children: [
              if (_error != null)
                Card(color: Colors.amber.shade100, child: Padding(padding: const EdgeInsets.all(12), child: Text(_error!))),
              SwitchListTile(
                title: const Text('Só apps usados hoje ou com regra'),
                value: _onlyUsed,
                onChanged: (v) => setState(() => _onlyUsed = v),
              ),
            ]);
          }
          final app = apps[i - 1];
          final rule = _rules[app.packageName];
          final used = sys[app.packageName] ?? 0;
          final recorded = rec[app.packageName] ?? 0;
          return ListTile(
            leading: app.icon != null ? Image.memory(app.icon!, width: 40, height: 40) : const Icon(Icons.apps),
            title: Text(app.label),
            subtitle: Text([
              'Uso (sistema): ${formatDuration(used)} • registrado: ${formatDuration(recorded)}',
              if (rule != null) _ruleSummary(rule),
            ].join('\n')),
            isThreeLine: rule != null,
            trailing: rule == null
                ? const Icon(Icons.add_circle_outline)
                : Icon(rule['blockedNow'] == true ? Icons.block : Icons.timer,
                    color: rule['blockedNow'] == true ? Colors.red : Colors.blue),
            onTap: () => _edit(app, rule),
          );
        },
      ),
    );
  }

  String _ruleSummary(Map r) {
    final parts = <String>[];
    if (r['alwaysBlocked'] == true) parts.add('Bloqueio total');
    if (r['dailyLimitMinutes'] != null) {
      final rem = r['remainingMs'] as num?;
      parts.add('Limite ${r['dailyLimitMinutes']} min'
          '${rem != null ? ' • resta ${formatDuration(rem.toInt())}' : ''}');
    }
    if (r['blockStart'] != null) parts.add('Bloqueado ${r['blockStart']}–${r['blockEnd']}');
    final state = r['blockedNow'] == true ? 'Regra: BLOQUEAR agora' : 'Regra: liberado agora';
    return '${parts.join(' • ')}\n$state';
  }

  Future<void> _edit(InstalledApp app, Map? current) async {
    final changed = await showModalBottomSheet<bool>(
      context: context,
      isScrollControlled: true,
      builder: (_) => _RuleEditor(app: app, current: current, backend: _backend),
    );
    if (changed == true) _load();
  }
}

class _RuleEditor extends StatefulWidget {
  final InstalledApp app;
  final Map? current;
  final PolicyBackend backend;
  const _RuleEditor({required this.app, required this.current, required this.backend});
  @override
  State<_RuleEditor> createState() => _RuleEditorState();
}

class _RuleEditorState extends State<_RuleEditor> {
  late final TextEditingController _limit;
  String? _start;
  String? _end;
  bool _always = false;

  @override
  void initState() {
    super.initState();
    final c = widget.current;
    _limit = TextEditingController(text: c?['dailyLimitMinutes']?.toString() ?? '');
    _start = c?['blockStart'] as String?;
    _end = c?['blockEnd'] as String?;
    _always = c?['alwaysBlocked'] == true;
  }

  Future<String?> _pick(String? initial) async {
    final p = initial?.split(':');
    final t = await showTimePicker(
      context: context,
      initialTime: p != null ? TimeOfDay(hour: int.parse(p[0]), minute: int.parse(p[1])) : const TimeOfDay(hour: 21, minute: 0),
    );
    if (t == null) return initial;
    return '${t.hour.toString().padLeft(2, '0')}:${t.minute.toString().padLeft(2, '0')}';
  }

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: EdgeInsets.fromLTRB(16, 16, 16, 16 + MediaQuery.of(context).viewInsets.bottom),
      child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        Text('Regra: ${widget.app.label}', style: Theme.of(context).textTheme.titleLarge),
        Text(widget.app.packageName, style: Theme.of(context).textTheme.bodySmall),
        SwitchListTile(title: const Text('Bloqueio total'), value: _always, onChanged: (v) => setState(() => _always = v)),
        TextField(
          controller: _limit,
          keyboardType: TextInputType.number,
          decoration: const InputDecoration(labelText: 'Limite diário (minutos)', hintText: 'vazio = sem limite'),
        ),
        const SizedBox(height: 12),
        Row(children: [
          Expanded(child: OutlinedButton(
            onPressed: () async { final v = await _pick(_start); setState(() => _start = v); },
            child: Text('Bloquear de: ${_start ?? '--:--'}'),
          )),
          const SizedBox(width: 8),
          Expanded(child: OutlinedButton(
            onPressed: () async { final v = await _pick(_end); setState(() => _end = v); },
            child: Text('até: ${_end ?? '--:--'}'),
          )),
          IconButton(onPressed: () => setState(() { _start = null; _end = null; }), icon: const Icon(Icons.clear)),
        ]),
        const SizedBox(height: 16),
        Row(children: [
          if (widget.current != null)
            TextButton(
              onPressed: () async {
                await widget.backend.deleteRule(widget.app.packageName);
                if (context.mounted) Navigator.pop(context, true);
              },
              child: const Text('Remover regra'),
            ),
          const Spacer(),
          FilledButton(
            onPressed: () async {
              final hasWindow = _start != null && _end != null;
              await widget.backend.saveRule(AppRule(
                packageName: widget.app.packageName,
                dailyLimitMinutes: int.tryParse(_limit.text.trim()),
                blockStart: hasWindow ? _start : null,
                blockEnd: hasWindow ? _end : null,
                alwaysBlocked: _always,
              ));
              if (context.mounted) Navigator.pop(context, true);
            },
            child: const Text('Salvar'),
          ),
        ]),
      ]),
    );
  }
}
