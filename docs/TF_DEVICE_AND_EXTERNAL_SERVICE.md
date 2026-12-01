# SafeLab – validación TB2

Parche sobre Android v2.5.3 recibido; no modifica el backend ni el contrato de registro.

1. Abrir el proyecto en Android Studio con SDK 35 y JDK 17 compatible. Sincronizar y ejecutar en el dispositivo físico con Internet. Se conserva la URL Render y USE_LOCAL_MOCKS=false.
2. Almacenamiento local: cambiar idioma a español y tema a oscuro. Forzar detención desde Ajustes > Aplicaciones > SafeLab y abrir de nuevo. Las preferencias deben persistir. En Device Explorer de una build debug revisar shared_prefs/safelab_ui_preferences.xml. No borrar datos de la app.
3. Recurso interno: iniciar sesión como gerente con acceso a equipos, entrar a Equipos y pulsar Guardar archivo CSV. Elegir Descargas en el selector nativo y abrir el archivo desde Archivos. El CSV contiene id, name, category, location y status de los equipos autorizados y filtrados. Usar datos ficticios para la demo; no guardar información clínica en ubicaciones públicas.
4. Servicio externo: desde login abrir registro de empresa. En correo corporativo escribir demo@gmail.com y pulsar Comprobar dominio del correo. Debe mostrar un MX encontrado. Repetir con demo@safelab-demo.invalid y sin Internet para comprobar los errores. No crear una empresa para estas pruebas. Solo se transmite el dominio a Google Public DNS. No se acredita titularidad ni se envía OTP; la ausencia de MX tampoco prueba por sí sola que no se acepte correo.
5. Backend: iniciar sesión y mostrar equipos autorizados. El cliente utiliza POST /auth/login y GET /integration/bootstrap del backend configurado. No mostrar JWT ni contraseñas.

## Pruebas

En PowerShell: `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug`. Se incluyen pruebas unitarias del dominio y registros MX. No se ejecutaron aquí: no se dispone del SDK Android ni entorno Gradle configurado. Probar el guardado en dispositivo físico; si se destruye la actividad mientras está abierto el selector, repetir la exportación.

## Verificación real de correo (siguiente integración)

Spring Boot debe generar un desafío OTP de un solo uso con expiración, límites de reintentos y persistencia segura. Brevo envía el correo con una API key guardada exclusivamente en backend. Diseñar los endpoints según el código del servidor y conservar los requisitos de activación y pago. Nunca incluir la clave en Android, Git ni el APK.

## Referencias

- https://developer.android.com/training/data-storage/shared/documents-files
- https://developers.google.com/speed/public-dns/docs/doh/json
- https://developers.brevo.com/docs/send-a-transactional-email

## Conventional commits sugeridos

- feat(identityaccess): check corporate email domain via Google Public DNS
- feat(facilityassets): save authorized equipment CSV using Android document picker
- feat(shared): persist language and theme preferences
