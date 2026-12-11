import 'package:flutter/material.dart';

import 'application_management/apps_page.dart';
import 'reports/status_page.dart';
import 'settings/permissions_page.dart';

void main() => runApp(const ParentalControlApp());

/// FASE 0 — prova de viabilidade Android. Roda no aparelho da criança e
/// concentra permissões, estatísticas, regras e estado de aplicação.
class ParentalControlApp extends StatelessWidget {
  const ParentalControlApp({super.key});

  @override
  Widget build(BuildContext context) => MaterialApp(
        title: 'Controle Parental',
        theme: ThemeData(colorSchemeSeed: Colors.indigo, useMaterial3: true),
        home: const _Home(),
      );
}

class _Home extends StatefulWidget {
  const _Home();
  @override
  State<_Home> createState() => _HomeState();
}

class _HomeState extends State<_Home> {
  int _i = 0;
  static const _titles = ['Permissões', 'Apps e uso', 'Status'];

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: Text('Prova Android • ${_titles[_i]}')),
        body: IndexedStack(index: _i, children: const [PermissionsPage(), AppsPage(), StatusPage()]),
        bottomNavigationBar: NavigationBar(
          selectedIndex: _i,
          onDestinationSelected: (i) => setState(() => _i = i),
          destinations: const [
            NavigationDestination(icon: Icon(Icons.lock_open), label: 'Permissões'),
            NavigationDestination(icon: Icon(Icons.apps), label: 'Apps e uso'),
            NavigationDestination(icon: Icon(Icons.shield), label: 'Status'),
          ],
        ),
      );
}
