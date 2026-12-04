# Teste isolado da allowlist

Na raiz do projeto, com `javac` e `java` do JDK no PATH (PowerShell):

```powershell
$out = Join-Path ([System.IO.Path]::GetTempPath()) 'TouchFixAllowlistTest'
New-Item -ItemType Directory -Force $out | Out-Null
javac -d $out app/src/main/java/br/com/touchfix/s10fe/FirmwareCompatibility.java tests/FirmwareCompatibilityTest.java
if ($LASTEXITCODE -ne 0) { throw 'Falha na compilação do teste' }
java -cp $out br.com.touchfix.s10fe.FirmwareCompatibilityTest
```

Esperado: `OK: 11 checks`. Não usa Android SDK, não chama Binder e não comprova a compilação do APK.
