# SafeLab · TB2 — Guía de integración, validación y despliegue

**Candidata de entrega académica | 2026-12-01**

Esta entrega contiene cinco repositorios completos. No es una publicación en producción ni un conjunto de APK ya compilados. No se han realizado operaciones de escritura en Render, Neon, GitHub ni Firebase. No se incluyen nuevas credenciales, claves de firma ni secretos.

## 1. Cambios por repositorio

| Repositorio | Versión candidata | Cambios |
|---|---|---|
| safelab-platform-api | 2.5.2 | Registra aceptación de T&C v1.0 y fecha de servidor para empresa e invitación; compatibilidad con clientes previos; scripts de datos y CRUD; consultas de diagnóstico. |
| safelab-frontend | 2.5.2 | T&C ES/EN en registro y menú, aceptación obligatoria, corrección de registro por invitación (correo proviene de la invitación), consulta externa de registros MX, traducciones y tests Node. |
| safelab-mobile-app | 2.5.4 (versionCode 5) | SharedPreferences para idioma/tema; Google DNS MX; exportar archivo CSV con selector nativo; T&C ES/EN en registro y menú; URL de prueba configurable en debug. |
| safelab-flutter-app | 0.4.1+5 | Conserva SQLite y caché de solo lectura; T&C ES/EN actualizado en registro y accesible dentro de la sesión; consulta DNS MX; exportación CSV mediante MethodChannel al selector Android; URL de prueba configurable. |
| safelab-business-website | candidata TB2 | Páginas estáticas T&C ES/EN y enlaces relativos en footer, compatibles con GitHub Pages. |

Se conservan los contratos REST existentes, los Bounded Contexts, roles, restricciones, rutas de despliegue y migraciones Flyway V1–V4. No se reemplaza el backend con Firebase. La aceptación se guarda en `users.extra_attributes` (JSONB existente), sin migración adicional. La versión 1.0 de términos es la misma en Android, Flutter, Web y Landing Page; revisar con el equipo que `contact@safelab.io` (correo publicado en el landing original) sea operativo, y confirmar retención, regiones, transferencias y referencias éticas antes de un uso con datos reales.

## 2. Antes de reemplazar archivos o subir a GitHub

1. Guarda copia de cada repositorio y verifica `git status`. Si hay trabajo de compañeros sin integrar, no lo sobrescribas.
2. Extrae cada ZIP en una carpeta independiente. No reemplaces `.git`, `.env`, `local.properties`, llaves ni configuraciones personales. Para el repositorio real, aplica únicamente el delta sobre la revisión de origen (ver `TB2_CAMBIOS.md` dentro de cada ZIP). Compara contra el estado actual de `develop` o `main` de GitHub; los ZIP provienen de las instantáneas que compartiste, no de la rama remota actual.
3. Crea una rama de prueba en cada repo, por ejemplo `feature/tb2-final-integration`. Nunca subas directamente a `main` sin aprobar el gate de validación.
4. En Neon, crea una rama/base de pruebas aislada. Usa las credenciales de esa rama en el backend local o en un servicio de staging. No ejecutes scripts de reset ni seeds automáticos en producción.
5. Verifica que las versiones candidatas superen la versión actualmente distribuida. Si el equipo ya publicó una versión superior, incrementa `versionCode`/`+build` manteniendo el mismo `applicationId` y la misma clave de firma.

## 3. Probar backend local (Spring Boot, Java 21, Maven)

Necesitas JDK 21, Maven y una BD PostgreSQL de pruebas que tenga usuarios/roles compatibles con el setup original. Sigue también `docs/DEPLOY_RENDER_NEON_AV2.md` del backend. Desde PowerShell en la raíz del backend:

```powershell
java -version
mvn -version
npm run check:data
mvn test
mvn -DskipTests package
```

Configura únicamente datos de prueba (usa valores reales de tu rama aislada, no publiques los secretos):

```powershell
$env:SPRING_PROFILES_ACTIVE = 'postgres'
$env:DB_URL = 'jdbc:postgresql://HOST_DE_PRUEBA:5432/BASE_DE_PRUEBA?sslmode=require'
$env:DB_USER = 'USUARIO_APP_PRUEBA'
$env:DB_PASSWORD = 'CONTRASENA_APP_PRUEBA'
$env:FLYWAY_USER = 'USUARIO_MIGRACION_PRUEBA'
$env:FLYWAY_PASSWORD = 'CONTRASENA_MIGRACION_PRUEBA'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:5173,http://127.0.0.1:5173'
$env:SAFELAB_REQUIRE_TERMS = 'true'
mvn spring-boot:run
```

En otra terminal:

```powershell
Invoke-RestMethod 'http://localhost:8080/api/v1/health'
```

Esperado para la candidata: `status=UP`, `storage=POSTGRESQL`, `version=2.5.2`. Abrir `http://localhost:8080/swagger-ui.html`. Si usas un servicio staging con HTTPS, sustituye la URL en cada cliente.

### Registro de empresas e invitaciones

- `POST /api/v1/auth/register/company`: añadir `termsAccepted: true`, `termsVersion: "1.0"` al cuerpo de registro actual. Probar ambos segmentos: `laboratory` y `pharmaceutical` con RUC y correos nuevos de prueba.
- `POST /api/v1/auth/register/invitation`: utilizar invitación pendiente y no vencida de una organización con suscripción activa; añadir los mismos campos.
- Con `SAFELAB_REQUIRE_TERMS=true`, una petición sin aceptación o con versión incorrecta debe devolver HTTP 400 `TERMS_NOT_ACCEPTED` (si el resto del cuerpo es válido).
- Con `SAFELAB_REQUIRE_TERMS=false` (valor por defecto para transición), clientes antiguos sin ambos campos siguen funcionando; si presentan una aceptación inválida, se rechaza. El servidor registra la aceptación únicamente cuando recibe ambos campos válidos.
- **El código existente crea cuentas pendientes.** No se cambian las reglas de activación, verificación empresarial ni pago. No se ha implementado aprobación automática ni envío OTP. El correo DNS es orientativo. Para la demostración de CRUD utiliza un gerente de prueba que ya esté activo; no presentes las cuentas pendientes como activas. Si el profesor exige usar las cuentas nuevas inmediatamente para CRUD, debe acordarse e implementarse un flujo autorizado de aprobación/activación y suscripción antes de la sustentación.

## 4. Datos variados y CRUD (script incluido, no automático)

El seed original contiene 10 activos y 12 sensores en total, distribuidos entre tres organizaciones; no equivale a 20 activos visibles por cada gerente. El script nuevo genera 20 equipos ficticios con nombres, categorías y ubicaciones distintas por sede elegida; no usa datos clínicos reales. Consulta primero las sedes y los registros existentes. Usar solo una organización de demostración.

Desde la raíz del backend, Node 18+ (recomendado 22):

```powershell
# Vista previa sin acceso a ninguna API ni escritura:
node scripts/seed-tb2-equipment.mjs
```

Obtén un token temporal con Swagger `POST /auth/login` (gerente de la organización de prueba) y comprueba `/auth/me` y `/facilityassets/facilities`. No guardes token ni contraseña en el repositorio. Configura las variables manualmente:

```powershell
$env:SAFELAB_API_BASE_URL = 'http://localhost:8080/api/v1'
$env:SAFELAB_DEMO_TOKEN = 'TOKEN_TEMPORAL_DEL_GERENTE_DE_PRUEBA'
$env:SAFELAB_DEMO_ORG = 'ID_ORGANIZACION_DE_PRUEBA'
$env:SAFELAB_DEMO_FACILITY = 'ID_SEDE_DE_PRUEBA'
$env:SAFELAB_DEMO_CONFIRM = 'YES_TEST_TENANT'
# Comprueba C/R/U/D mediante un activo nuevo y lo elimina al finalizar:
node scripts/seed-tb2-equipment.mjs --crud
# Inserta los 20 registros; omite nombres de demostración ya existentes:
node scripts/seed-tb2-equipment.mjs --apply
Remove-Item Env:SAFELAB_DEMO_TOKEN
```

El script exige un gerente y sede de la organización explícita. No borra registros al usar `--apply`; los registros de auditoría generados por el CRUD se conservan. Si un POST se interrumpe por red, vuelve a consultar antes de repetirlo. Repite para el segundo segmento si el equipo requiere 20 registros visibles allí. Estos datos son ejemplos académicos representativos, no mediciones reales de laboratorios.

En Neon SQL Editor o pgAdmin conectado a la BD de pruebas, ejecuta `database/diagnostics/verify_tb2.sql`. Verás conteos por empresa, nombres distintos, ID y estado del registro, y versión/fecha de los T&C aceptados. Si RLS limita resultados, usa un rol autorizado. No mostrar hashes, correos, tokens ni credenciales.

## 5. Web App (Vue/Vite)

Desde la raíz del frontend:

```powershell
node --version
npm install
node scripts/verify-data.mjs
node scripts/test-email-domain.mjs
$env:VITE_API_BASE_URL = 'http://localhost:8080/api/v1'
npm run build
npm run dev
```

Abre `http://localhost:5173`. Revisa el registro de empresa y de invitación, enlace a términos, aceptación, consulta DNS y acceso a T&C desde sidebar. Verifica que web y móvil lean la misma sede/organización. Tras probar localmente, recompila con la URL pública para publicar; Vite incorpora la variable durante build. Si creaste `package-lock.json` después de `npm install`, revisa el diff y consérvalo para builds reproducibles.

## 6. Android nativo (Kotlin + Jetpack Compose)

Abre el directorio raíz en Android Studio. JDK 17/21 según configuración de Gradle y Android SDK API 35 instalados. La candidata conserva `applicationId=pe.edu.upc.safelab`, `versionCode=5`. La URL por defecto de debug y release es el backend Render existente. Para probar local sin escribir en producción, usa emulador:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug -PsafelabApiUrl=http://10.0.2.2:8080/api/v1
```

Si usas el servidor staging HTTPS, reemplaza `http://10.0.2.2:8080/api/v1` por esa URL. `10.0.2.2` solo sirve en emulador Android. En un celular físico, utiliza staging HTTPS (o para debug, una IP de red local accesible, con firewall y backend configurados).

Para el APK de evaluación que consume Render:

```powershell
.\gradlew.bat :app:clean :app:testDebugUnitTest :app:assembleDebug
```

Archivo `app/build/outputs/apk/debug/app-debug.apk`. El debug se firma con la clave de la computadora. Para release firmado, usa Android Studio > Build > Generate Signed App Bundle or APK > APK, con la clave que el equipo ya usa; no compartas el keystore. Revisa `docs/TF_DEVICE_AND_EXTERNAL_SERVICE.md`.

Validar en un equipo físico: inicio, registro, lectura de términos, bloqueo sin aceptación, DNS `demo@gmail.com` y `demo@safelab-demo.invalid`, almacenamiento local al reiniciar proceso, Equipment > Save CSV file (seleccionar Descargas y abrir archivo), CRUD, sincronización con Flutter, permisos, logout y conexión fallida. No uses la cuenta del profesor para crear datos.

## 7. Flutter

Conserva el proyecto y arquitectura de tus compañeros. Necesitas SDK Flutter con Dart compatible con `sdk: ^3.12.0` del `pubspec.yaml`, JDK 21 y SDK Android. Su identificador ya era distinto (`pe.edu.upc.safelab.flutter`). En la raíz:

```powershell
flutter --version
flutter doctor
flutter pub get
flutter analyze
flutter test
flutter run --dart-define=SAFELAB_API_BASE_URL=http://10.0.2.2:8080/api/v1
```

Para evaluación con Render:

```powershell
flutter build apk --release
```

Archivo `build/app/outputs/flutter-apk/app-release.apk`. El proyecto original firma release con clave de debug para evaluación académica; usa la misma computadora/clave para actualizar una instalación. No es una firma de producción de Google Play. Sigue `docs/distribution.md`.

Validar los mismos flujos del Android nativo. En `Equipment`, el botón `Save CSV file` guarda mediante `MethodChannel("safelab/device_files")` y `ACTION_CREATE_DOCUMENT`. El botón original `Export CSV` sigue copiando al portapapeles. La función nativa nueva está disponible en Android; no se pretende afirmar soporte de iOS o Flutter Web. Se conservó SQLite para preferencias y copia de solo lectura en Flutter. No almacenar secretos en el CSV.

## 8. Servicio externo y recurso interno: evidencia mínima

- En las dos aplicaciones y en Web, en registro de empresa, ingresa un correo y pulsa `Check email domain`. Google Public DNS recibe solo el dominio (por ejemplo `gmail.com`), nunca la contraseña, token ni parte local del correo. Una respuesta con MX confirma que se encontraron registros de correo del dominio; un dominio inválido/no disponible recibe su propio estado. Es una comprobación opcional y no impide el registro. No prueba la existencia del buzón, su titularidad ni envía correo. No equivale a verificación por OTP. Documentación: https://developers.google.com/speed/public-dns/docs/doh/json.
- En ambas apps, desde los equipos autorizados, pulsa `Save CSV file`, elige un nombre y ubicación, y abre el archivo en el gestor nativo. Solo se incluyen `id,name,category,location,status` en el archivo nuevo. Si el selector se cancela no se escribe; ante destrucción de actividad, repite la operación. No se requieren permisos generales de almacenamiento. Documentación: https://developer.android.com/training/data-storage/shared/documents-files.
- Guarda tema e idioma, fuerza detención y reabre. Android usa SharedPreferences; Flutter, SQLite. Flutter también ofrece una copia de lectura de ciertos registros si falla la conexión dentro de la sesión.

## 9. Landing Page (GitHub Pages)

Desde la carpeta del sitio:

```powershell
python -m http.server 8000
```

Abrir `http://localhost:8000/`, ir al footer, abrir `terms-en.html` y `terms-es.html`. Verifica ambas páginas y enlaces existentes hacia la Web App. Para GitHub Pages mantén las URLs relativas. No necesitas build de Vite ni servicios adicionales para la landing.

## 10. Orden de publicación — solo si todos los gates pasaron

1. Integra y prueba los cambios en ramas feature/develop. Revisa `git diff` y resuelve cambios de tus compañeros antes de fusionar.
2. **Backend primero.** Render Docker Web Service: conserva `DB_URL`, `DB_USER`, `DB_PASSWORD`, `FLYWAY_USER`, `FLYWAY_PASSWORD`, `CORS_ALLOWED_ORIGINS`, `SPRING_PROFILES_ACTIVE=postgres`; no cambies la BD de producción por staging. `Dockerfile` ahora copia `safelab-platform-api-2.5.2.jar`, coherente con POM. Mantén `SAFELAB_REQUIRE_TERMS=false` inicialmente. No modificar migraciones ya aplicadas. Verifica `/api/v1/health`, Swagger, login antiguo, CRUD y registro nuevo en entorno controlado.
3. **Frontend.** En Render conserva `VITE_API_BASE_URL=https://safelab-platform-api.onrender.com/api/v1`. Build command habitual `npm install && npm run build`, publish directory `dist` si es Static Site; si la configuración vigente es otra, consérvala y valida los enlaces SPA. En el backend, CORS debe incluir `https://safelab-frontend.onrender.com` y cualquier origen autorizado existente (sin slash final).
4. **Landing Page.** Publica las páginas HTML y footer mediante el flujo GitHub Pages actual. Comprueba los enlaces en el sitio publicado.
5. **Aplicaciones móviles.** Genera APK contra Render después de comprobar API y Web. Verifica ambas instalaciones y sube a Firebase App Distribution.
6. Tras confirmar que los clientes activos ya tienen los términos 1.0, cambia en Render `SAFELAB_REQUIRE_TERMS=true` y prueba nuevamente ambos tipos de registro. Versiones anteriores que no envían T&C ya no podrán registrar; el login de cuentas existentes no se afecta. Si hay clientes antiguos necesarios, conserva temporalmente `false` y documenta la transición.

No publicar desde un ZIP directamente si el repositorio remoto ha cambiado. En caso de fallo, revierte el commit mediante Git, o selecciona una versión previamente funcional de Render; no revertir SQL aplicado de manera improvisada. No se necesita migración de base de datos para esta entrega.

## 11. Firebase App Distribution

Distribución manual: https://console.firebase.google.com/ y documentación https://firebase.google.com/docs/app-distribution/android/distribute-console?apptype=apk.

1. Abrir proyecto SafeLab o crear uno de pruebas. Registrar las apps Android `pe.edu.upc.safelab` y `pe.edu.upc.safelab.flutter` por separado. No cambiar sus IDs actuales.
2. En App Distribution, subir el APK firmado de cada aplicación. Añadir release notes con versión y cambios; no subir el ZIP de código como APK.
3. Invitar al profesor `pcsidque@upc.edu.pe` y a tu propio correo en ambos releases. El evaluador necesitará una cuenta activa de SafeLab y permisos adecuados para los módulos de demostración. No publicar cuentas privilegiadas.
4. Aceptar tu invitación, instalar y validar ambas apps en dispositivo físico. Capturar releases y estado de los testers. Si la firma difiere de la ya instalada, no puede actualizarse: utiliza la clave original o desinstala únicamente una instalación de pruebas propia si corresponde.
5. No es necesario agregar SDK de Firebase, archivo `google-services.json` ni migrar autenticación a Firebase para la carga manual de APK. Firebase es distribución; no sustituye Google DNS como servicio funcional.

## 12. Ensayo de la exposición (12–15 min + preguntas)

| Tiempo | Evidencia |
|---|---|
| 0:00–2:00 | Firebase: dos releases, invitación al docente, apps instaladas. |
| 2:00–5:00 | Registro de empresa laboratory y pharmaceutical (datos de prueba distintos), mostrar T&C antes de aceptar y dentro de la app; estado pendiente real. |
| 5:00–9:00 | Con el mismo gerente activo: crear equipo en Android; consultar en Flutter; modificar en Flutter; refrescar en Android/Web; eliminar el registro nuevo sin dependencias. Repetir con sensor si el tiempo alcanza. |
| 9:00–11:00 | Neon: mostrar conteos de datos variados y aceptación de términos (sin información privada). Mostrar registros de auditoría si procede. |
| 11:00–14:00 | Tema/idioma persistente, archivo CSV real en gestor de archivos, backend, consulta externa MX válida/no válida. |
| 14:00–15:00 | Evidencias de videos concluidos y cierre. |

El video de exposición debe cubrir infografía del problema, Problem Statement, Hypothesis Statements, Product Backlog y herramienta, Sprint Backlogs, repositorios y aportes reales de cada estudiante, Landing Page, Firebase, interacción Android/Flutter, datos variados, cuatro requisitos y conclusiones. Preparar también About the Product, About the Team y Validation. Para resolver la diferencia de tiempos entre statement (máximo 15 min) y pautas de clase (15–20 min), un video de 15 min es la opción conservadora. No se han creado videos, invitaciones ni evidencias ficticias.

## 13. Gate de salida: estado real

### Comprobaciones realizadas en esta sesión

- PASS: fixture original del backend (`npm run check:data`): 3 organizaciones, 19 usuarios, 12 sensores, 10 activos y 21 permisos.
- PASS: `node scripts/verify-data.mjs` (272 aserciones de datos, RBAC y relaciones).
- PASS: `node scripts/test-email-domain.mjs` (8 aserciones de extracción de dominio/clasificación de respuesta).
- PASS: sintaxis Java de 77 archivos; no verifica tipos ni dependencias Spring.
- PASS: sintaxis Kotlin de 123 archivos incluyendo el bridge de Flutter; no verifica tipos ni dependencias Android/Gradle.
- PASS: sintaxis JavaScript de 220 archivos/bloques `<script>`; no equivale a compilar templates Vue.
- PASS: igualdad de 12 secciones por idioma de T&C en cuatro productos, parseo de 16 JSON, XML de manifiestos y POM, IDs diferentes y JAR coherente, migraciones V1–V4 intactas.
- PASS: vista previa del script de 20 equipos, sin ejecutar altas remotas.
- BLOCKED: `npm install --offline` (dependencias no presentes en caché), por lo tanto no se ejecutó el build Vite.
- BLOCKED: Gradle no descarga su distribución (`UnknownHostException` para services.gradle.org), Android SDK no disponible. No se ejecutó unit test Android ni se generó APK.
- BLOCKED: Flutter/Dart y Maven no instalados en este entorno. No se ejecutó `flutter analyze`, `flutter test`, build APK, `mvn test` ni empaquetado Docker.
- BLOCKED: las consultas públicas de health y frontend Render no fueron accesibles desde esta sesión; no se ha comprobado estado del despliegue, CORS real ni Neon. No se ha ejecutado flujo DNS real desde los nuevos clientes, solo pruebas deterministas de clasificación.

### Pendiente antes de merge/release

- [ ] Backend: tests Maven, PostgreSQL real de staging, Swagger y compatibilidad de registros.
- [ ] Web: `npm run build` y flujos navegador completos.
- [ ] Android: compilación, pruebas y dispositivo físico.
- [ ] Flutter: analyze, tests, compilación y dispositivo físico.
- [ ] Dos segmentos, usuarios pendientes y gerente activo, roles/aislamiento, CRUD cruzado, 20 datos representativos visibles.
- [ ] T&C confirmados por equipo, comparación con landing desplegada, datos de contacto operativos.
- [ ] Firebase: releases, invitación, instalación real, evidencias.
- [ ] Render / Neon: health, persistencia, CORS, smoke tests, rollback previsto.
- [ ] Informe final, repositorios, contribuciones reales y videos.

No se garantiza una compilación funcional hasta completar los gates anteriores. Si una prueba falla, no publiques en main: corrige en la rama y repite la validación.
