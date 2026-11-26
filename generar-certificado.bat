@echo off
REM Regenera el certificado TLS autofirmado para https://localhost (valido 825 dias)
del /Q src\main\resources\ssl\sagit-keystore.p12 2>nul
keytool -genkeypair -alias sagit -keyalg RSA -keysize 2048 -validity 825 -storetype PKCS12 ^
  -keystore src\main\resources\ssl\sagit-keystore.p12 -storepass sagit2026 ^
  -dname "CN=localhost, OU=SA-GIT, O=Universidad Continental, C=PE" -ext "SAN=dns:localhost,ip:127.0.0.1"
echo Listo. Exporta el certificado para Postman con:
echo keytool -exportcert -rfc -alias sagit -keystore src\main\resources\ssl\sagit-keystore.p12 -storepass sagit2026 -file sagit.crt
pause
