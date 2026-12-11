# Riscos técnicos — Android

| # | Risco | Impacto | Mitigação |
|---|---|---|---|
| 1 | **UsageStatsManager** depende de "Acesso ao uso", concedido manualmente pelo usuário e revogável. Eventos podem atrasar alguns segundos; uso de app aberto antes da meia-noite não entra no dia. | Detecção e contagem param se revogado. | Serviço detecta perda da permissão, registra erro e o painel marca "não aplicada". Futuro: avisar o responsável. |
| 2 | **Sem DevicePolicyManager** para app comum. Só Device Owner suspende apps de verdade, e virar Device Owner exige aparelho sem contas/zerado. | Bloqueio comum é interceptação, não proibição do sistema. | Interceptação por sobreposição como padrão; Device Owner como modo "reforçado" documentado. Não prometer bloqueio de sistema. |
| 3 | **Criança pode contornar**: revogar sobreposição/acesso ao uso, forçar parada, desinstalar, modo seguro. | Restrição deixa de valer. | Estado efetivo reportado (heartbeat). Futuro: alerta ao responsável quando o aparelho fica sem sinal; Device Owner impede desinstalação. |
| 4 | **Accessibility API**: Play exige declaração e uso alinhado à política; apps de controle parental que dependem dela têm alto risco de reprovação. | Rejeição na loja. | Não usada na prova. Só considerar com justificativa formal, divulgação proeminente e consentimento. |
| 5 | **Foreground service `specialUse`** (Android 14+) exige justificativa no Play Console; usuário pode dispensar a notificação. | Revisão na loja; serviço morto por fabricantes agressivos (Xiaomi, Samsung, etc.). | Justificativa declarada no manifesto; pedir isenção de otimização de bateria; `START_STICKY`. Testar por fabricante. |
| 6 | **Boot**: `BOOT_COMPLETED` só chega depois do primeiro desbloqueio; alguns fabricantes exigem "autoinício" manual. Android 15 restringe tipos de FGS iniciados no boot (specialUse é permitido). | Janela sem controle após reiniciar até o desbloqueio. | Registro de `lastBootReceivedAt` e `serviceStartOrigin=boot` para comprovar. |
| 7 | **Abrir telas em segundo plano** é restrito desde o Android 10 e endurecido nas versões seguintes. | Tela de bloqueio pode não aparecer. | Bloqueio é janela de sobreposição (não Activity); com ela visível o app pode levar à tela inicial. |
| 8 | **`QUERY_ALL_PACKAGES`** é restrita na Play. | Reprovação. | Usamos `<queries>` só para apps com ícone na tela inicial. |
| 9 | **Distribuição fora da Play**: Google está exigindo verificação de desenvolvedor para instalação de APKs em aparelhos certificados (rollout por país em 2026). | APK de teste pode ser barrado. | Para testes: instalação via `adb install` ou fluxo avançado; para produção, conta de desenvolvedor verificada. |
| 10 | **Conteúdo dentro de apps** (ex.: vídeos no YouTube) não é visível. | — | Não prometer. Medimos apenas tempo por app. |
| 11 | **Privacidade/LGPD** (dados de criança). | Legal. | Guardar só totais diários por app, 7 dias locais; nada de conteúdo, URL ou localização. |

Referências: [Mudanças em FGS](https://developer.android.com/develop/background-work/services/fgs/changes), [Inícios em segundo plano](https://developer.android.com/guide/components/activities/background-starts), [Política de Accessibility na Play](https://support.google.com/googleplay/android-developer/answer/10964491), [Verificação de desenvolvedor](https://developer.android.com/developer-verification).
