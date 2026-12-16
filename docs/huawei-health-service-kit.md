# Solicitud Huawei Health Service Kit para GYM

Objetivo: leer en GYM los datos del reloj Huawei (pasos, calorías, distancia,
pulso, SpO2, estrés, peso y sueño) por la vía oficial, sin puentes de pago.
El conector ya está en la app; solo falta que Huawei apruebe la solicitud y
poner el App ID y el App secret en `local.properties` (nunca en el repo).

En claro desde el principio:

- Huawei solo comparte los datos generados **después** de vincular la
  cuenta. No hay historial anterior a la autorización.
- La revisión tarda unos **10 días hábiles** y los permisos se pueden usar
  unas 24 horas después de la aprobación.
- La aprobación de prueba admite hasta **100 usuarios**: de sobra para
  empezar y para la beta cerrada.
- A desarrolladores **particulares** Huawei les da el nivel de apertura
  «básico» y puede pedir publicar una app móvil; si la solicitud se rechaza
  por ese motivo, la vía documentada es una cuenta de desarrollador de
  empresa.
- Sin coste: cuenta de desarrollador gratuita.

## Lo que tiene que aceptar Manu (solo esto)

1. Crear la cuenta de desarrollador en https://developer.huawei.com/consumer/es/
   con su HUAWEI ID (el mismo de Huawei Health) y completar la
   **verificación de identidad** (particular). Es el único paso personal:
   nadie puede hacerlo por él.
2. Aceptar los términos de HUAWEI Developers y de Health Service Kit cuando
   la consola los presente.
3. Cuando llegue el correo de aprobación, pasar a Muse el **App ID** y el
   **App secret** por un canal seguro (no en el repo ni en un commit): se
   guardan en `local.properties` y la siguiente compilación ya trae el botón
   «Vincular cuenta Huawei» en Salud.

Todo lo demás (crear el producto, rellenar formularios, marcar permisos) se
puede preparar con él delante o guiado paso a paso; los textos están abajo
listos para pegar.

## Pasos en la consola (guiados)

1. **Cuenta y verificación**: HUAWEI Developers → registrarse con HUAWEI ID
   → verificación de identidad de particular.
2. **Crear el producto**: Console → **HUAWEI ID** → **Apply for HUAWEI ID**
   → tipo de producto **Server app** (o Web app) → nombre `GYM` →
   **Callback URL**: `gym://huawei-oauth` (la misma que usa la app; si la
   consola exige una URL https, se registra esa y se cambia
   `HUAWEI_REDIRECT_URI` en `local.properties`).
   Anotar **App ID** (Client ID) y **App secret** (Client secret).
3. **Pedir Health Service Kit**: Console → **Health Service Kit** →
   **Apply for Health Service Kit** → elegir el mismo producto → marcar solo
   permisos de **lectura**:
   - Actividad: **Steps**, **Calories**, **Distance**
   - Salud: **Heart rate**, **SpO2 (oxygen saturation)**, **Stress**,
     **Body fat / height & weight** (peso), **Sleep**
4. **Justificación de uso** (pegar tal cual, ajustar si piden otro idioma):

   > GYM es una aplicación Android de entrenamiento y nutrición. Con el
   > consentimiento expreso del usuario (OAuth HUAWEI ID), lee de Huawei
   > Health Service Kit, en modo de solo lectura, pasos, calorías,
   > distancia, frecuencia cardíaca, SpO2, estrés, peso y sueño para
   > mostrarlos en la tarjeta de salud de la app y para que su entrenador
   > integrado ajuste recomendaciones de carga y descanso sobre datos
   > reales (p. ej. avisar si el sueño fue corto). No se escribe ningún
   > dato en la cuenta Huawei, no se venden datos ni se comparten con
   > terceros, y el usuario puede desvincular la cuenta en cualquier
   > momento desde la app, lo que borra los tokens del dispositivo.

   Versión en inglés, por si el formulario la pide:

   > GYM is an Android training and nutrition app. With the user's explicit
   > consent (HUAWEI ID OAuth), it reads steps, calories, distance, heart
   > rate, SpO2, stress, body weight and sleep from Huawei Health Service
   > Kit in read-only mode, to display them on the app's health card and to
   > let its built-in coach adjust load and rest recommendations based on
   > real data (e.g. warning after a short night's sleep). No data is
   > written back to the Huawei account, no data is sold or shared with
   > third parties, and users can unlink their account at any time from the
   > app, which deletes the tokens from the device.

5. **Enviar y esperar**: correo de Huawei en unos 10 días hábiles. Si piden
   aclaraciones, responder con la justificación de arriba.
6. **Tras la aprobación** (permisos activos ~24 h después): poner en
   `local.properties`:

   ```properties
   HUAWEI_APP_ID=<App ID>
   HUAWEI_APP_SECRET=<App secret>
   HUAWEI_REDIRECT_URI=gym://huawei-oauth
   ```

   Compilar, abrir Salud → «Vincular cuenta Huawei», autorizar con HUAWEI ID
   y en Huawei Health permitir compartir datos con Health Kit
   (Yo → Gestión de privacidad) si la app lo pide.

## Cómo funciona el conector ya construido

- OAuth 2.0 HUAWEI ID (authorization code + `access_type=offline`): scopes
  de solo lectura `step.read`, `calories.read`, `distance.read`,
  `heartrate.read`, `oxygensaturation.read`, `stress.read`,
  `heightweight.read`, `sleep.read` (más `openid`).
- Lectura REST en `https://health-api.cloud.huawei.com/healthkit/v2`:
  `sampleSet:polymerize` para pasos/calorías/distancia/pulso de hoy y
  SpO2/estrés/peso recientes; `healthRecords` para el sueño de anoche.
- Tokens guardados cifrados en el móvil; refresco automático (access token
  ~1 hora, refresh ~180 días). Desvincular borra los tokens.
- Los datos Huawei alimentan la tarjeta de salud y al entrenador IA,
  fusionados con Health Connect sin duplicar (Health Connect manda donde
  tiene dato; Huawei rellena los huecos).
- Sin credenciales, la pantalla de Salud explica que falta la aprobación y
  ofrece la alternativa del puente Health Sync. Nada se finge.

## Estado

Conector construido y subido el 2026-12-16; pendiente solo la aprobación de
Huawei y poner las credenciales en `local.properties`.

## Riesgos conocidos

- Si Huawei rechaza la cuenta particular (nivel básico), vías: publicar la
  app (beta cerrada) o cuenta de desarrollador de empresa.
- La Callback URL con esquema propio (`gym://`) puede no ser aceptada por la
  consola para Server/Web app; en ese caso se registra una https y se sirve
  una página mínima que redirija al deep link, o se pasa al SDK HMS Account
  Kit. Se decide con la respuesta real de la consola, sin inventar.
- Los datos de Huawei Health no suben a la nube en tiempo real: puede haber
  retraso de minutos a horas según el tipo de dato.
