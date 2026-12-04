# Changelog

## 0.4.0 — candidata à primeira release pública
- Interface, estados do serviço, notificações e atalho em português e inglês; detalhes de diagnóstico de baixo nível podem permanecer em português.
- GitHub Actions para teste e compilação; workflow de assinatura e release em rascunho a partir de tag.
- versionCode 5 e UserService version 5. Mantém a allowlist e a chamada Samsung sem alterações.
- Licença MIT. Testes de allowlist e recursos bilíngues aprovados localmente; compilação Android e validação física da v0.4.0 ainda pendentes.

## 0.3.1 — 2026-12-04 (validação funcional em um aparelho)
- Permite SM-X520 / X520XXSBDZK3 (Android 17, OXM; CSC ativo EUX no aparelho testado) após retorno 1 e `set_note_mode,1:OK` via ADB.
- Preserva X520ZCSBCZK2 e rejeita outras compilações/modelos.
- Incrementa versionCode para 4 e versão do UserService para 4, para não reutilizar a implementação anterior da allowlist.
- Atualiza interface, cabeçalho de diagnóstico e documentação. Não altera chamada Samsung, temporização, permissões ou opções de proteção.
- Validação: teste Java isolado da allowlist; APK compilado pela mantenedora e testes funcionais relatados como bem-sucedidos em X520XXSBDZK3, inclusive sem USB e após sair do Notes. Consumo e confiabilidade de longo prazo não medidos. Aceite ADB isolado não comprova eficácia física.

## 0.3.0 — experimental
- Reconexão, serviço persistente, diagnóstico, retomada opcional após reboot, WakeLock e reforço Notes experimentais. Ver README.

## 0.2 — CHN
- UserService Shizuku com UID shell 2000 validado no firmware X520ZCSBCZK2.
