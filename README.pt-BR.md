# S10 FE Touch Fix — v0.4.0

**v0.4.0 — candidata assinada à primeira release pública.** A compilação automatizada, os testes de compatibilidade e tradução e a verificação da assinatura do APK foram aprovados. O rascunho da release foi gerado em 04/12/2026; a publicação e os testes físicos da v0.4.0 ainda estão pendentes. Os resultados físicos abaixo são da v0.3.1. A interface segue o idioma do dispositivo (português ou inglês como alternativa).

[Releases / downloads](https://github.com/augustaklug/S10-FE-Touch-Fix/releases) · [Resultado da compilação assinada](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/runs/47439814367) · [Licença MIT](LICENSE)

[English](README.md) | Português brasileiro

Aplicativo Android Java para um contorno de falha do touchscreen de um Galaxy Tab S10 FE Wi-Fi. Não corrige a causa física ou do driver, não exige root, não modifica firmware e não desbloqueia o bootloader. A v0.3.1 foi compilada e executada pela mantenedora em um SM-X520 com Android 17 (X520XXSBDZK3); todos os testes funcionais propostos foram relatados como bem-sucedidos, inclusive uso sem USB e após sair do Samsung Notes. Não é uma correção definitiva: autonomia de longo prazo, consumo de bateria e compatibilidade com outros aparelhos permanecem em aberto.

## Contexto técnico consolidado

- SM-X520, build CHN X520ZCSBCZK2, display BP4A.251205.006.X520ZCSBCZK2. A falha também foi observada no firmware global; o contorno funcionou no teste posterior com Android 17.
- Touch capacitivo Himax HX83102J, `sec_touchscreen` em `/dev/input/event10`; eventos e IRQ cessam após inatividade. S Pen independente, teclado físico e touchpad funcionam. A causa exata não foi confirmada.
- O Samsung Notes ativa `set_note_mode,1`; o modo impede o travamento se aplicado antes da falha. Aplicá-lo após o travamento pode não recuperar o toque. O ciclo de tela restaura a oportunidade de prevenção.
- Comando ADB comprovado: `adb shell service call SemInputDeviceManagerService 27 i32 1 i32 100 i32 1 i32 10 s16 1`. Loop a cada 1 s funcionou. Interface: `com.samsung.android.hardware.secinputdev.ISemInputDeviceManager`; transação 27, dispositivo 100, comando 10. Retorno 1 foi aceito; não mede o estado físico.
- v0.1: busca do serviço Samsung em processo de app comum falhou. v0.2: Shizuku UserService com UID shell 2000 funcionou. Shizuku 13.6.0.r1086 apresentou `provider is null moe.shizuku.privileged.api.shizuku 0`; revogar e conceder novamente a autorização resolveu, sem downgrade.
- Observação histórica no CHN: falha ao sair do Samsung Notes é reproduzível sem USB, mas não com ADB conectado. Usuária confirmou que não existe loop ADB paralelo. Não há ainda evidência de que a alimentação ou o gerenciamento de energia sejam a causa. O problema não foi relatado nos testes funcionais posteriores no OXM com v0.3.1.

## Migração para OXM — 04/12/2026

- SM-X520, PDA `X520XXSBDZK3`, display `CP2A.260605.016.X520XXSBDZK3`, Android 17, CSC ativo informado `EUX`. O CSC não integra a allowlist; não se presume compatibilidade com outras compilações ZTO/OXM.
- Shizuku iniciado por ADB, conforme informado pela usuária. O serviço Samsung e o comando `set_note_mode` continuam disponíveis; HAL 2.0. Samsung Notes alterou `NOTE_APP` de 0 para 1.
- Teste real: `adb shell service call SemInputDeviceManagerService 27 i32 1 i32 100 i32 1 i32 10 s16 1` retornou `Parcel(00000000 00000001 ...)`; `dumpsys` registrou `NOTE_APP: 1` e `cmd_result` registrou `set_note_mode,1:OK`. Isso comprova o aceite do comando via shell. Os testes posteriores com a v0.3.1 confirmaram funcionamento relatado do aplicativo no Android 17; não há medições instrumentadas de autonomia.
- v0.3.1: allowlist exata das duas compilações, versão do APK e do UserService incrementadas, identificação na interface e no diagnóstico atualizada. Transação Samsung e lógica de proteção preservadas.
- Teste unitário da allowlist executável com JDK 17+ (sem Android SDK): ver `tests/README.md`. O APK foi compilado pela mantenedora no Android Studio e testado no tablet; não é distribuído neste pacote de código-fonte.

## Alterações da v0.3 (preservadas)

- Reconexão com espera progressiva de 1 a 32 s após falhas Binder ou desconexão; não encerra após três erros. Espera de 35 s para conexão; se Shizuku parar ou perder autorização, verifica novamente a cada 5 s. Renovação da autorização ainda depende do usuário.
- Serviço em primeiro plano, notificação persistente, `START_STICKY`, opções salvas. Retomada opcional após reiniciar, se proteção estava habilitada. Android pode impedir a inicialização em segundo plano ou matar o serviço; abrir o app também tenta retomá-lo. Shizuku precisa ser iniciado manualmente após reboot.
- Histórico local com data/hora, reconexões, contadores, eventos de tela/energia, estado de economia/idle, maior intervalo entre comandos, atrasos e heartbeat a cada ~15 s. Rotação em dois arquivos de ~128 KiB. Botão de marcação manual e exportação TXT via seletor Android. Não grava conteúdo das notas, não envia logs automaticamente.
- Intervalos de 0,25/0,5/1/2 s; 1 s padrão. Economia opcional pausa comandos com tela desligada. Reforços de curta duração ao ligar tela ou mudar alimentação.
- WakeLock parcial experimental somente com tela ligada; renovado a cada 5 min, com timeout de 10 min, liberado ao apagar a tela ou parar o serviço. Não mantém a tela acesa. Pode elevar o consumo e não garante que o driver mantenha o modo.
- Reforço Notes opcional: requer acesso de uso (Usage Access); consulta eventos de atividade, registra apenas transições relacionadas ao Notes, reduz intervalo para 250 ms enquanto o Notes está em primeiro plano e por 5 s após a saída detectada. Eventos podem atrasar; não intercepta o comando do Notes, não é garantia de prevenção.
- Recuperar touchscreen: reaplica e orienta bloqueio/desbloqueio físico; não simula o botão de energia nem afirma recuperar um controlador congelado. Atalho Touch Fix nas configurações rápidas abre o app e alterna a proteção, inclusive se estiver aguardando Shizuku. Não é um atalho silencioso.
- Trava de firmware mantida no cliente e no UserService: somente SM-X520 com `X520ZCSBCZK2` ou `X520XXSBDZK3` (esta última adicionada na v0.3.1 após teste real via ADB). Outros builds exigem validação independente.

## Baixar e instalar o APK

A primeira release assinada foi gerada como rascunho. Após a publicação, acesse [Releases](https://github.com/augustaklug/S10-FE-Touch-Fix/releases), abra **Assets** e baixe:

- `S10-FE-Touch-Fix-v0.4.0.apk` — aplicativo Android assinado.
- `SHA256SUMS.txt` — hash SHA-256 para conferência de integridade.

O rascunho ainda não está disponível publicamente. Até a publicação, é possível compilar a partir do código-fonte, conforme as instruções abaixo. Evite APKs de fontes não confiáveis.

Para conferir a integridade do APK no PowerShell, execute na pasta do download e compare o resultado com o hash publicado:

```powershell
Get-FileHash .\S10-FE-Touch-Fix-v0.4.0.apk -Algorithm SHA256
```

**Migração da versão debug:** se o APK anterior foi assinado com outra chave, o Android não aceitará a atualização direta. Exporte os diagnósticos e anote as configurações, desinstale o Touch Fix anterior e instale o APK assinado. A desinstalação apaga os dados locais. Conceda novamente a autorização no Shizuku. As futuras releases oficiais utilizarão a mesma chave de assinatura.

Abra o APK no tablet e permita a instalação por essa fonte, se solicitado. Em seguida, siga a configuração de uso abaixo.

## Uso diário

- Instale e inicie o [Shizuku](https://github.com/RikkaApps/Shizuku/releases) por ADB ou depuração sem fio (sem root). Para parear, siga o fluxo exibido no Shizuku.
- Autorize o Touch Fix no Shizuku e permita notificações; configure ambos os apps com bateria sem restrições. Ative a proteção, com intervalo de 1 s, economia de tela, WakeLock e reforço Notes desativados. Se desejar retomada após reinicialização, habilite essa opção.
- Após reiniciar, inicie manualmente o Shizuku. Se a proteção estava habilitada e a retomada automática também, o Touch Fix tentará reconectar; caso não retome, abra o Touch Fix e confirme o estado. Se o toque já travou, bloqueie/desbloqueie fisicamente.
- Não é necessário manter o computador conectado. O pareamento sem fio normalmente persiste.

## Compilar no Windows

1. Android Studio: SDK Platform 35, Build-Tools 35.0.0, JDK 17 ou 21. Android Gradle Plugin 8.7.3, Gradle 8.9.
2. Extraia o ZIP e abra S10FETouchFix. Sincronize. O projeto não contém Gradle Wrapper binário; se necessário selecione Gradle 8.9 ou use `powershell -ExecutionPolicy Bypass -File .\build-windows.ps1` na raiz. O script baixa a distribuição oficial e verifica o SHA-256 publicado.
3. Pare a proteção da versão anterior, se instalada. Compile e instale sobre a versão antiga com a mesma chave debug: Android Studio Run ou `C:\platform-tools\adb.exe install -r app\build\outputs\apk\debug\app-debug.apk`.
4. Abra Shizuku, confirme em execução e autorizado. Se ocorrer `provider is null`, revogue e conceda novamente a autorização e force o encerramento do Touch Fix antes de reabrir.
5. Abra Touch Fix, permita notificações. A v0.3 introduziu novo arquivo de preferências; a v0.3.1 o preserva. Confira opções e ative a proteção manualmente pela primeira vez.

## Protocolo para o caso Notes/USB

1. Inicialmente, economia desligada, intervalo de 1 s, WakeLock e reforço Notes desligados. Ative, confirme aceites e bloqueie/desbloqueie. Desconecte o USB. Abra e saia do Notes; aguarde pelo menos 10 s sem tocar, teste o toque. Se falhar, use S Pen para marcar falha e exportar o histórico antes de reconectar o cabo. Teste bloquear/desbloquear sem parar o serviço.
2. Repita, mantendo outras configurações, com WakeLock ativado. Para alterar opções pare a proteção, altere e reative; faça um ciclo de tela antes de comparar. Se persistir, teste reforço Notes com acesso de uso concedido. Opcionalmente teste 0,5 s ou 0,25 s, observando consumo.
3. Compare três condições quando possível: sem cabo, conectado a carregador de tomada e conectado ao computador via ADB (sem loop). Isso ajuda a separar alimentação de outros efeitos da depuração.
4. Exporte o histórico pelo seletor de arquivos mesmo sem USB. O log mostra se houve lacunas nos aceites ou falha de conexão; aceites contínuos não excluem sobrescrita de Note Mode ou falha do driver.
5. Se o serviço for encerrado, configure bateria sem restrições para Touch Fix e Shizuku, conforme disponibilidade. Após reboot inicie Shizuku novamente. Para parar definitivamente use Parar; não envia `set_note_mode,0` para evitar provocar o travamento. Bloqueie/desbloqueie para retorno ao comportamento normal.

Diagnóstico opcional via ADB (quando conectado):
```
.\adb.exe shell dumpsys SemInputDeviceManagerService | Select-String "NOTE_APP"
.\adb.exe shell cat /sys/class/sec/tsp/cmd_result
.\adb.exe logcat -d -s S10FETouchFix
```

Referências: https://github.com/RikkaApps/Shizuku-API ; https://developer.android.com/reference/android/app/usage/UsageStatsManager ; https://developer.android.com/develop/background-work/services/fgs/service-types .

## Limitações e relatos

Consulte [achados técnicos](docs/TECHNICAL-FINDINGS.md) e [protocolo de testes](docs/TESTING.md). Não execute chamadas Binder em compilações não verificadas. Este projeto independente não é afiliado à Samsung. Não publique JARs de firmware, logs com dados pessoais ou chaves de assinatura. O código e a documentação originais deste projeto são disponibilizados sob a [licença MIT](LICENSE). As dependências de terceiros mantêm suas próprias licenças. O firmware e os componentes proprietários da Samsung não são distribuídos.

## Compilação e releases automatizadas

O [GitHub Actions](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/workflows/build.yml) compila os APKs e testa a allowlist e os recursos de tradução. O [workflow de release assinada](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/workflows/release.yml) utiliza a chave permanente do projeto, verifica o APK, calcula o SHA-256 e cria uma release em rascunho a partir de uma tag válida.

| Validação | Situação da v0.4.0 |
| --- | --- |
| Compilação automatizada Android | [Aprovada](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/runs/47438868964) |
| Testes de compatibilidade e tradução | Aprovados |
| Assinatura e verificação do APK | [Aprovadas](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/runs/47439814367) |
| Criação da release em rascunho | Concluída |
| Validação física do APK assinado no tablet | Pendente |
| Publicação da release | Pendente |

Consulte o [guia de releases](docs/RELEASING.md). Os testes automatizados não verificam o funcionamento físico do touchscreen nem medem o consumo de bateria.
