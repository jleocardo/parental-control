# parental-control

Controle parental (responsável + criança). **Foco atual: Android.** iOS fica preparado na estrutura, sem implementação (sem conta Apple Developer por enquanto).

| Pasta | Conteúdo |
|---|---|
| `apps/mobile` | App Flutter (interface compartilhada) |
| `native/android` | Módulo Kotlin: uso, restrições, permissões, serviço em segundo plano, sincronização |
| `native/ios` | Reservado (FamilyControls / DeviceActivity / ManagedSettings) |
| `backend` | Reservado. Provedor ainda não escolhido (Firebase descartado por ora) |
| `documentation` | Arquitetura, riscos, roteiro de testes |
| `tests` | Matriz de testes |

## APK de teste
Cada push em `main` gera o APK de debug no GitHub Actions e publica na release **poc-android**.

Docs principais:
- [Arquitetura](documentation/architecture/ARQUITETURA.md)
- [Riscos técnicos Android](documentation/permissions/RISCOS_ANDROID.md)
- [Roteiro de teste da prova Android](documentation/testing/ROTEIRO_PROVA_ANDROID.md)
