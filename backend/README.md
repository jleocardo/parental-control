# Backend (reservado)

Provedor não definido. O app usa a interface `PolicyBackend`
(`apps/mobile/lib/core/backend/policy_backend.dart`) com implementação local.
Contrato esperado: política completa versionada por criança; o aparelho aplica só versões
mais novas (idempotente) e reporta `appliedPolicyVersion`, mecanismo e último erro.
