# Arquitetura — versão atual (Android primeiro)

## Decisões
- **Android agora, iOS depois.** Estrutura e contratos já separam código compartilhado (Flutter) de nativo (Kotlin / futuro Swift). iOS não será tratado como equivalente.
- **Backend: indefinido.** Firebase descartado por ora. O app depende só da interface `PolicyBackend`; a FASE 0 usa armazenamento local.
- **Fonte única de verdade:** a política de cada criança é um documento versionado no backend. O aparelho guarda cópia local (offline) e aplica apenas versões mais novas.

## Camadas
```
Flutter (apps/mobile/lib)            UI responsável / criança, regras, relatórios
   │  MethodChannel parental_control/native
Kotlin (native/android)
   ├─ usage          UsageStatsManager → uso do dia, app ativo, tempo registrado
   ├─ restrictions   PolicyStore (cache), RuleEvaluator, BlockOverlay, Restrictor
   ├─ permissions    acesso ao uso, sobreposição, notificações, bateria
   ├─ background     EnforcementService (FGS specialUse), BootReceiver
   └─ synchronization EnforcementStatusStore (estado efetivo), PolicySync (idempotente)
Backend (futuro)                     políticas versionadas, auditoria, recompensas validadas
```

## Três estados independentes (exigência do projeto)
| Estado | Onde | Exemplo |
|---|---|---|
| Estatística | `usage` (sistema) + `RecordedUsageStore` (registrado) | 45 min hoje |
| Regra configurada | `PolicyStore` (versão N) | limite 60 min, 21:00–07:00 |
| Restrição efetiva | `EnforcementStatusStore` | serviço vivo, mecanismo OVERLAY, versão N aplicada |

O painel só mostra "ativa" quando o serviço deu sinal nos últimos 5 s **e** existe mecanismo de restrição disponível.

## Mecanismos de restrição no Android
| Mecanismo | Condição | Força | Uso |
|---|---|---|---|
| Interceptação por sobreposição (`SYSTEM_ALERT_WINDOW` + UsageStats) | App comum, permissões concedidas pelo usuário | Média: a criança pode revogar permissões nas Configurações | **Padrão da prova** |
| `setPackagesSuspended` (DevicePolicyManager) | App é **Device Owner** (provisionado com aparelho zerado / QR / adb) | Alta: bloqueio do próprio sistema | Opcional, detectado automaticamente |
| AccessibilityService | Política restrita da Play Store | Alta para detecção | **Não usado.** Ver riscos |

## Fluxo de sincronização (futuro backend)
1. Responsável altera regra → backend grava política versão N+1 + AuditLog.
2. Push silencioso só com "há política nova" (sem dados sensíveis).
3. Aparelho busca a política por conexão autenticada → `PolicySync.applyPolicy(N+1)`.
4. Serviço aplica, registra `appliedPolicyVersion` e mecanismo → reporta ao backend.
5. Painel mostra "aplicada" apenas após confirmação do aparelho.
