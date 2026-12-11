# Roteiro — prova de viabilidade Android

Instale o APK da release `poc-android` no celular de teste.

0. **Configurações restritas (Android 13+, APK fora da Play Store)**: ao ativar "Acesso ao uso" aparece "Acesso negado ao app". Isso é esperado. Feche o aviso, vá em Configurações > Apps > Controle Parental (ou botão "Abrir informações do app" na aba Permissões) > ⋮ > **Permitir configurações restritas**, confirme, e tente de novo. O mesmo vale para "Sobrepor a outros apps".
1. **Permissões**: aba Permissões → conceder Acesso ao uso, Sobrepor a outros apps, Notificações, Ignorar otimização de bateria. Todos ficam verdes.
2. **Apps**: aba Apps e uso → lista aparece com ícones.
3. **Estatísticas**: use YouTube (ou outro) por 2–3 min, volte e puxe para atualizar. "Uso (sistema)" sobe.
4. **Registro de tempo**: aba Status → Iniciar controle. Use um app por 2 min. "registrado" sobe para ele.
5. **Restrição real**: defina limite de 1 min (ou bloqueio total) num app. Abra o app → deve voltar à tela inicial com a tela "está bloqueado". Status mostra "Bloqueios aplicados" e "Último bloqueio".
6. **Horário**: defina janela de bloqueio que inclua o horário atual → mesmo comportamento.
7. **Reboot**: com controle iniciado, reinicie o celular, desbloqueie, abra o app restrito (deve ser bloqueado sem abrir o nosso app). Depois, no Status: "Serviço iniciado em ... (boot)".
8. **Idempotência**: Status → Testar sincronização idempotente → "ignorada (ok)" e "aplicada (ok)".
9. **Honestidade de estado**: revogue "Sobrepor a outros apps" → Status deve mostrar "Restrições NÃO estão sendo aplicadas".

Anote marca/modelo/versão do Android e o que falhou.
