# Changelog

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
