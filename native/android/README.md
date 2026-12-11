# Módulo nativo Android (Kotlin)

Compilado junto com o app via `sourceSets` em `apps/mobile/android/app/build.gradle.kts`.
Canal único com o Flutter: `parental_control/native` (`bridge/NativeBridge.kt`).

| Pacote | Responsabilidade |
|---|---|
| `usage` | UsageStatsManager: uso do dia, app em primeiro plano, tempo registrado, lista de apps |
| `restrictions` | Regras, avaliação, sobreposição de bloqueio, suspensão (Device Owner) |
| `permissions` | Verificação/solicitação de acesso ao uso, sobreposição, notificações, bateria |
| `background` | Serviço em primeiro plano e reinício após boot |
| `synchronization` | Estado efetivo de aplicação e aplicação idempotente de política versionada |
