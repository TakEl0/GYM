# Privacidad de GYM

> Estado a 2026-12-17. Este documento refleja lo que la app hace hoy y
> es la base de la futura política pública (Play Store). Antes de
> publicarla faltan el responsable del tratamiento y un correo de
> contacto: eso lo decide Manu, no se inventa aquí. La misma explicación,
> en lenguaje llano, vive dentro de la app en Herramientas → «Tus datos
> y privacidad» (`DatosLocalesGYM.kt`); si un día cambia lo que la app
> envía, se actualizan los dos sitios en el mismo cambio.

## Qué datos guarda GYM y dónde

Todo vive en el móvil del usuario, en el almacenamiento interno de la
app (base de datos Room y carpeta de fotos de evolución): perfil,
rutinas y bloques, sesiones y series, comidas, planes con tomas e
ingredientes, ingestas, adherencia, agua, peso, medidas corporales,
gimnasios y máquinas, lista de la compra, análisis de técnica por
vídeo (solo el resumen, nunca el vídeo), fotos de evolución y tests de
tiempo. La copia automática de Android está desactivada
(`allowBackup=false`), así que los datos no suben por esa vía.

## Qué sale del móvil

Hoy, ningún dato personal:

- El modelo de pose de MediaPipe se descarga una vez desde Google; el
  vídeo y las fotos se analizan en el móvil, no se guardan (vídeo) ni
  salen de él (fotos).
- El mapa de gimnasios carga teselas de OpenStreetMap (osmdroid).
- Health Connect, solo si el usuario lo conecta: lectura con permisos
  por tipo de dato (sueño, pasos, frecuencia cardíaca, peso,
  entrenamientos) y escritura de las sesiones terminadas. Los permisos
  se pueden revocar en el sistema cuando quiera.
- Supabase (cuenta, sincronización y comunidad) y Huawei Health
  Service Kit están construidos pero inactivos sin credenciales ni
  aprobación. Cuando se activen será con consentimiento explícito,
  diciendo qué se sincroniza, y esta política se actualizará antes.

## Permisos

Cámara solo para la técnica en directo, pedida en contexto con
explicación previa. Ubicación aproximada solo si el usuario toca
«Cerca de mí» en el mapa. Salud solo los tipos aceptados en la hoja del
sistema. Ningún permiso es obligatorio para entrenar y registrar.

## Derechos del usuario (RGPD), ejercibles en la propia app

- **Acceso:** Herramientas → «Tus datos y privacidad» enseña los
  conteos reales por tipo de dato.
- **Portabilidad:** exportación legible en CSV desde esa pantalla y
  copia completa restaurable en JSON desde Herramientas → Copia de
  seguridad (las fotos viajan solo como metadatos, avisado en pantalla).
- **Supresión:** borrado total local desde esa pantalla, con
  confirmación fuerte (escribir BORRAR): las 24 tablas y los archivos
  de foto, dejando la app como recién instalada. No toca datos fuera
  de la app (Health Connect, Huawei Health, archivos guardados por el
  usuario) ni cierra la sesión; los permisos se revocan en Android.

Cuando exista cuenta, el borrado de cuenta y de los datos en servidor
se añadirá a esta misma pantalla antes de abrir la comunidad, junto
con moderación y denuncia (ver `docs/plan-desarrollo.md`, Fase 3).
