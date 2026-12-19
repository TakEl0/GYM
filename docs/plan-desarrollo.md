# Plan de desarrollo de GYM

Objetivo: una app de entrenamiento y nutrición para cualquier persona, haga
el entrenamiento o la dieta que haga, con comunidad, solo Android de momento
y una posible parte premium para otros usuarios. Sin costes de
infraestructura para el propietario en esta fase.

Principios: datos siempre en local (offline-first), Supabase solo para
cuenta/sincronización/comunidad; cada fase termina con APK probado por Manu
vía CI; nada se da por hecho sin su sí en lo que afecte a producto.

## Fase 0 — Base fiable (en curso)

Qué falta / se desarrolla:
- [x] CI en GitHub Actions: tests + APK en cada cambio.
- [x] Datos siempre en Room; fuera el modo simulado en memoria.
- [x] Eliminar repositorios Fake sin uso en producción (quedan solo los que
  usan las pruebas o el modo sin sesión).
- [x] Resolver duplicidades: perfil único (`EntidadPerfilUsuario`, migración
  8→9 que fusiona datos) y mappers fusionados en `Mappers`.
- [x] Migraciones de Supabase versionadas en `supabase/` (esquema inicial
  con RLS, sin aplicar al proyecto real hasta introspectar su baseline).
- [ ] Actualizar stack (Compose, Room, Supabase, SDK).
  (Hecho: APK versionado retirado de `apks/`; la CI publica el artefacto.)

Cómo: cambios pequeños en rama, CI en verde antes de fusionar, sin cambiar
lo que el usuario ve. Criterio de salida: Manu instala el APK, registra
peso/comida/entreno, cierra y reabre, y todo sigue ahí.

## Fase 1 — Núcleo que funciona de verdad

- Entrenamiento en vivo pulido: series, descansos, 1RM, historial.
  (Hecho 2026-12-16: series de calentamiento marcadas aparte —numeración
  C1, C2..., sin arrancar el descanso largo y sin contar para volumen,
  progreso ni récords—, RPE opcional por serie (escala 1-10, editable),
  botón «Repetir última» con un toque, resumen final con volumen efectivo,
  calentamiento aparte, RPE medio y récord de peso por ejercicio frente a
  tu historial; migración Room 10→11 sin pérdida y tests. Ya existían
  descanso con aviso sonoro/vibración, editar/borrar serie y carga sugerida.)
- Rutinas: crear/editar propias e importar PDF de cualquier entrenador o
  nutricionista (no solo Naturvitia), con revisión antes de guardar.
  (Hecho: editor manual de rutinas —crear, editar, duplicar y eliminar con
  confirmación; nombre, descripción, días, bloques reordenables con series,
  reps, peso y descanso; alta de ejercicio nuevo si el catálogo no lo tiene;
  validación en el caso de uso con tests; orden de bloques persistido con
  migración Room 9→10 sin pérdida—. Importación PDF genérica de rutina de cualquier entrenador:
  parser de texto (días, series x reps, rangos, peso y descanso) con tests,
  ejercicios que falten se crean en el catálogo, un solo día se revisa en
  el editor antes de guardar y varios días se guardan con aviso.
  Importación PDF genérica de dieta de cualquier profesional: parser de
  texto (días, tomas desayuno/almuerzo-media mañana/comida/merienda/cena/
  post-entreno con hora, alimentos con g/kg, unidades, ml y rangos sin
  inventar gramaje) con tests; en Nutrición se revisa y edita alimento a
  alimento antes de guardar, y al confirmar reemplaza el plan de cada
  fecha afectada en local.)
- Nutrición: pauta por comidas, registro con cumple / libre / no cumple,
  comida libre semanal, adherencia semanal, agua diaria.
  (Hecho: agua diaria, botones cumple / libre / no cumple por toma —también
  sin dieta importada, con tomas fijas— y resumen semanal de adherencia
  (lunes a domingo, conteos y porcentaje cumple/(cumple+no cumple), con la
  libre aparte sin penalizar) en la pantalla de Nutrición, guardado en local.
  Indicador de comida libre semanal en la tarjeta de resumen (0/1 disponible,
  1/1 usada con día y toma, aviso si hay más de una), derivado de las marcas
  libre existentes, sin tabla nueva, con tests unitarios de la lógica.)
- Peso y medidas con gráfica y tendencia.
  (Hecho: tarjeta de tendencia en la pantalla de peso con gráfica de línea
  del historial local (eje por fechas), cambio total, cambio de los últimos
  30 días, media de los últimos 7 días, mínimo/máximo y dirección
  (subiendo/bajando/estable con umbral de 0,2 kg), con tests unitarios.
  Medidas corporales: tarjeta en la pantalla de peso con cintura, pecho,
  brazo, muslo y cadera en cm, guardadas en local por día (Room v8 con
  migración sin pérdida), último control, cambio de cintura y tests.)
- Lista de la compra desde la pauta.
  (Hecho: generación semanal consolidada desde los planes importados,
  agrupada por supermercado con paquetes comerciales, marcar comprado en
  local y compartir la lista como texto por WhatsApp u otra app, con tests.)

Cómo: primero modelo de datos y casos de uso con tests, después pantalla.
Cada módulo se prueba en el gimnasio real antes de pasar al siguiente.

## Fase 2 — Diseño y experiencia

- Sistema visual con la paleta de Manu (azules mar, blancos, marrones
  chocolate, verde militar), modo oscuro, iconos y estados vacíos cuidados.
  (Hecho el 2026-12-16: paleta aplicada en claro y oscuro con roles de
  Material 3 en todas las pantallas, selector Sistema/Claro/Oscuro en
  Perfil guardado en local, y estados vacíos cuidados en inicio, rutinas,
  entreno en vivo, nutrición, peso, gimnasio y técnica.)
- Onboarding corto: objetivo, nivel, equipamiento, pauta o sin pauta.
  (Hecho el 2026-12-16: tres preguntas de un toque, saltable, solo para
  quien empieza de cero; con rutinas o sesiones ya guardadas nunca bloquea.)
- Primera impresión premium: acceso, carga y onboarding.
  (Hecho el 2026-12-18 por la noche: las tres pantallas que se ven al
  abrir la app por primera vez —carga, acceso/registro y onboarding—
  con el sistema premium del resto: degradado de la paleta y tarjeta de
  marca en carga, formulario de acceso en tarjeta premium con avisos
  visibles de error y éxito y aviso honesto de que los datos se guardan
  en el móvil, y onboarding con cabecera de marca, barra de progreso
  «X de 3 respondidas», tarjetas por pregunta, opciones grandes con la
  elegida marcada y resumen de lo elegido al completar las tres. Sin
  cambiar textos que buscan los tests de punta a punta ni el
  comportamiento: saltar sigue siendo posible y quien ya tiene datos
  nunca ve el onboarding. Tests unitarios del progreso.)
- Pantallas monolíticas troceadas en componentes reutilizables.
  (Avance 2026-12-17: las tres pantallas más grandes —Evolución
  1.245 líneas, Nutrición 1.241 y Entrenamiento en vivo 945— troceadas
  en componentes por sección en el mismo paquete, sin cambiar
  comportamiento ni textos: PantallaEvolucionGYM queda en ~283 líneas
  con ComponentesEvolucionGYM, ComponentesTestsTiempoGYM y
  ComponentesHistorialTestsTiempoGYM; PantallaNutricionGYM en ~238 con
  ComponentesNutricionGYM, ComponentesTomasNutricionGYM y
  ComponentesResumenNutricionGYM; y PantallaEntrenamientoEnVivoGYM en
  ~348 con ComponentesEntrenamientoEnVivoGYM. Verificado el 2026-12-17: tests unitarios, compilación de APK y artefacto GYM-debug-apk (51,7 MB) en verde en la CI del commit b3252b8; rojo solo en el paso de emulador por timeout sin KVM.
  Hecho el 2026-12-17 por la noche el troceo de las tres siguientes
  (commit 046ce08), mismo patrón y sin cambiar textos ni comportamiento
  —solo mover código a componentes por sección en el mismo paquete,
  visibilidad internal solo donde la pantalla llama al componente e
  imports podados por archivo—: PantallaRutinasGYM de 788 a 330 líneas
  con ComponentesRutinasGYM (cabecera, calculadora de 1RM y estado
  vacío) y ComponentesTarjetaRutinaGYM (tarjeta, días, bloques y
  diálogo de construcción); PantallaDashboardGYM de 725 a 115 con
  ComponentesDashboardGYM (cabecera, resumen diario y métricas) y
  ComponentesAccesosDashboardGYM (accesos, salud, próxima rutina y
  comidas); y PantallaGimnasioGYM de 721 a 148 con
  ComponentesGimnasioGYM (cabecera, formulario, info y máquinas) y
  ComponentesCatalogoGimnasioGYM (importar catálogo y alternativas).
  Verificado paso a paso en la CI de ese commit (ejecución
  50138474616): «Tests unitarios» success, «Compilar APK debug»
  success, «Subir APK» success y artefacto GYM-debug-apk publicado
  (54,2 MB); el paso de emulador sigue rojo por falta de KVM, que no
  es fallo de este bloque. Con esto la tarea de troceo queda hecha.
  La actualización de stack se
  deja para después de la prueba del lunes 21: cambiar SDK/librerías
  a tres días de probarla en el gimnasio es el riesgo que no toca.)

**Prueba en gimnasio real: lunes 2026-12-21.** Manu vuelve al gym ese día
y prueba la app en el flujo completo: abrir, crear/importar rutina, entreno
en vivo con series y descanso, guardar, cerrar y reabrir con los datos, y
registrar comida, agua y peso. Lo que falle ese día manda sobre el papel.

Cómo: tokens de diseño en Compose (color, tipografía, espaciado), una
pantalla cada vez, comparando antes/después con capturas.

## Fase 3 — Cuenta, sincronización y comunidad

- Cuenta Supabase (correo y Google), sincronización entre dispositivos,
  copia de seguridad y exportación de datos.
  (Adelantado en local el 2026-12-16: copia de seguridad completa sin
  cuenta ni servidor, desde Herramientas → «Copia de seguridad». Exporta
  todas las tablas de Room a un único archivo JSON versionado —cabecera
  con formato, versión, fecha y versión de BD— que el usuario guarda
  donde elija (SAF) o comparte; importar valida formato y versiones
  antes de tocar nada, enseña el resumen con conteos por tipo y fecha, y
  solo restaura tras confirmación explícita de que reemplaza los datos
  actuales, en una sola transacción Room: si algo falla, quedan los
  datos que había. Sin migración de BD y sin dependencias nuevas. Las
  fotos de evolución van solo como metadatos (fecha, vista y nombre de
  archivo), sin la imagen, porque se guardan a máxima resolución y en
  base64 la copia sería enorme; la pantalla lo avisa en claro y
  restaurar en el mismo móvil sigue viendo las fotos. Tests unitarios de
  ida y vuelta, validación y conteos. La CI emite anotaciones
  (::error::) con el motivo si la compilación o un test fallan, para
  diagnosticar sin descargar los logs completos. Pendiente de esta fase: cuenta
  Supabase, sincronización entre dispositivos y, si se decide, copia
  con las imágenes de evolución incluidas.)
- Comunidad: perfiles, publicaciones, reacciones, retos; moderación y
  denuncia desde el primer día.
- Privacidad: política clara, borrado de cuenta y de datos, RGPD.
  (Adelantado en local el 2026-12-17: pantalla «Tus datos y privacidad»
  en Herramientas con la explicación en lenguaje llano de dónde vive
  todo, qué sale del móvil —hoy ningún dato personal; Supabase y Huawei
  inactivos sin credenciales—, conteos reales por tipo de dato,
  exportación legible en CSV (peso, medidas, agua, adherencia, sesiones,
  series, comidas, rutinas, tests y técnica; separador «;» y coma
  decimal para Excel en español) y borrado total local con confirmación
  fuerte —escribir BORRAR—: las 24 tablas en una transacción, los
  archivos de foto de evolución y el onboarding reiniciado conservando
  el tema, diciendo en claro qué no borra (Health Connect, Huawei,
  copias guardadas, permisos, sesión). Tests unitarios del CSV y la
  confirmación e instrumentado de borrado real en emulador. Política en
  `docs/privacidad.md`, pendiente de responsable y contacto que decida
  Manu antes de publicarla. Pendiente de esta fase: borrado de cuenta y
  de datos en servidor cuando exista cuenta.)

Cómo: esquema y RLS versionados en el repo antes de tocar la app; la
comunidad no se abre hasta que moderación y privacidad estén listas.

## Fase 4 — Apertura y premium

- Ficha de Play Store, capturas, pruebas cerradas con gente real.
- Premium (a valorar): funciones avanzadas de análisis, importación
  ilimitada, retos; Manu siempre con todo desbloqueado.
- Métricas de uso anónimas y canal de comentarios dentro de la app.

Cómo: primero beta cerrada gratuita; premium solo si hay uso real que lo
justifique y sin pagar infraestructura por adelantado.

## Orden y ritmo

Fase 0 → 1 → 2 → 3 → 4. Dentro de cada fase, lo que Manu pruebe y falle
manda sobre el papel: se corrige antes de seguir. Las decisiones de
producto que no estén claras se hablan antes de programarlas.

## Entrenador IA y análisis de técnica (añadido 2026-12-13)

Petición de Manu: app ultra fiable, práctica y funcional; entrenador IA que
asesore y guíe siempre; análisis de técnica por vídeo (en directo o grabado);
y que Muse pueda registrar comidas en la app igual que desde la propia app.

### Cómo lo hacen los proyectos que ya existen

- Patrón dominante: MediaPipe Pose (33 puntos del cuerpo) en el dispositivo,
  ángulos articulares por geometría y reglas por ejercicio con umbrales
  (profundidad de sentadilla, alineación de rodillas, espalda neutra,
  trayectoria de la barra). No es «la IA mirando el vídeo»: es medición.
- Ejemplo documentado como skill: «Squat Check» (Hugging Face): subes vídeo
  lateral de sentadilla, MediaPipe en CPU, motor de reglas gratuito con el
  estándar de técnica en un archivo de datos (`criteria.json` + `SKILL.md`)
  citando la página del documento de coaching. Coste cero, privacidad con
  borrado a las 24 h.
- En Android/Kotlin hay referencias con MediaPipe Tasks Vision y CameraX
  (conteo de repeticiones y cues de técnica en el móvil, sin servidor).
- Skills de entrenador/nutrición para agentes ya publicadas en GitHub
  (personal-trainer-skill, nutrition-coach): sirven como referencia de
  estructura de conocimiento, no como dependencia.

### Cómo lo implementamos nosotros

1. **Técnica por vídeo de TODOS los ejercicios (en el móvil, gratis y
   privado):** corrección de Manu el 2026-12-16: «Técnica por video de todos
   los ejercicios, no solo esos, tiene que ser capaz de analizarlo todo».
   Motor genérico por patrón de movimiento —sentadilla, bisagra/peso muerto,
   empuje horizontal, empuje vertical, tirón horizontal, tirón vertical,
   zancada/unilateral, aislamiento de brazo, aislamiento de pierna y core—
   con reglas y umbrales por patrón en datos versionados; cada ejercicio del
   catálogo se clasifica en su patrón por nombre/grupo muscular, y el que no
   encaja usa reglas generales de postura, tempo y rango sin inventar técnica
   específica. Conteo genérico por la articulación principal del patrón.
   Primero vídeo grabado (MediaPipe Pose Landmarker en el móvil, fotogramas
   de la galería) y después en directo con CameraX. Resumen por serie
   guardado en local; el vídeo no sale del móvil ni se guarda.
   (Hecho 2026-12-16: modelo de 33 puntos, geometría de ángulos, reglas
   versionadas de los 10 patrones + general, clasificador de ejercicios,
   conteo por histéresis, pantalla de técnica con historial en Room
   —migración 11→12— y tests con poses sintéticas de varios patrones y del
   caso genérico. Adaptador MediaPipe para vídeo grabado incluido; el modelo
   ligero se descarga una vez en el móvil y queda en local. Pendiente:
   validación con vídeos reales en el gimnasio.)
   (Hecho 2026-12-16: análisis en directo con CameraX —vista previa con
   esqueleto dibujado encima, conteo de repeticiones y avisos por repetición
   en lenguaje llano con las mismas reglas versionadas y para todos los
   ejercicios, cámara trasera/frontal, permiso pedido en contexto con
   explicación y resumen guardable en el historial igual que el grabado.
   El vídeo nunca sale del móvil ni se guarda. Pendiente: validación en el
   gimnasio real con el móvil de Manu —encuadre, luz y umbrales—.)
2. **Entrenador IA:** capa de asesoramiento sobre los datos reales (rutina,
   sesiones, técnica, dieta, peso): qué ajustar, cuándo subir carga,
   avisos de estancamiento o de mala técnica repetida. Primero reglas
   explicables; el modelo de lenguaje, cuando se use, resume y conversa
   sobre datos ya calculados, no inventa cifras.
   (Hecho 2026-12-16: pantalla «Entrenador» desde Herramientas con motor de
   reglas explicables sobre lo registrado —subir carga si dos sesiones
   salieron a RPE 7 o menos, estancamiento si el 1RM estimado no mejora en
   4+ sesiones repartidas en 3+ semanas, récord reciente, semana floja de
   adherencia bajo el 60 %, descanso por sueño corto de Health Connect o
   racha sin pausa, agua corta, aviso de técnica repetido en los análisis
   de vídeo, cambio de peso claro en 30 días y próxima sesión según la
   rutina—. Cada recomendación enseña el dato real que la respalda; sin
   datos suficientes pide registrar en vez de inventar. Sin diagnósticos
   médicos. Tests de cada regla. Pendiente: entrenador conversacional con
   modelo de lenguaje sobre estas recomendaciones ya calculadas, Fases 3-4.)
3. **Muse conectado:** la app expone los datos vía Supabase con permisos por
   usuario; Muse registra comidas/entrenos por esa vía y la app los ve al
   sincronizar, igual que si se registraran en la app. Sin Supabase, la app
   sigue funcionando en local.
   (Preparado 2026-12-16: puerto `RegistroExternoEntrenador` en dominio con
   implementación `RegistroExternoNoDisponible` que declara en claro que
   aún no funciona; la pantalla del entrenador lo explica sin fingir
   sincronización. La Fase 3 enchufa la implementación real vía Supabase.)
4. **Fiabilidad:** tests de reglas de técnica con vídeos de referencia,
   CI en cada cambio, datos locales primero, copias de seguridad y
   exportación, y degradación elegante sin conexión.

Orden: se suma a la Fase 1 (técnica grabada y en directo de todos los ejercicios)
y crece en las Fases 3-4 (entrenador conversacional, premium).

## Rutina en PDF, maquinaria y evolución (añadido 2026-12-13)

### Importación de documentos

- PDF de dieta y PDF de rutina, de cualquier profesional: se extrae el
  contenido, se presenta una revisión editable y solo se guarda al
  confirmar. La rutina importada queda como plantilla reutilizable.

### Gimnasio y maquinaria

- Configuración del gimnasio: elegir proveedor o proveedores de maquinaria
  (p. ej. la marca de las máquinas del centro) y marcar qué máquinas y
  material hay disponibles.
- Guías de ejercicios por maquinaria: descarga de la guía oficial o de la
  ficha del ejercicio con esa máquina (ajustes, técnica, músculos), guardada
  en local para consultarla sin conexión.
- Rutina presentada con la maquinaria disponible en ese gimnasio: cada
  ejercicio se mapea a la máquina real; si está ocupada o no existe, un toque
  ofrece la misma máquina de otra marca o ejercicios similares con el mismo
  patrón y músculo, sin perder el historial ni el tiempo de descanso.
- El mapeo aprendido se recuerda por gimnasio: la próxima vez ya sale tu
  máquina.
  (Hecho 2026-12-16: sustitución rápida en el entrenamiento en vivo. Botón
  «Máquina ocupada» en cada ejercicio: un toque ofrece primero la misma
  máquina de otra marca libre en tu gimnasio y después ejercicios similares
  con el mismo músculo ejecutables ya (máquina libre o peso libre, tabla
  Naturvitia primero), sin ofrecer máquinas no disponibles ni ausentes.
  Aplicar conserva series, repeticiones y descanso del bloque y el descanso
  en curso; las series ya hechas quedan en el historial con su ejercicio
  real y siguen contando para el progreso. Si eliges la misma máquina de
  otra marca, el mapeo se aprende y la preparación de la sesión lo usa
  primero la próxima vez. Tests del cálculo y del ViewModel.
  Hecho 2026-12-16: guías de ejercicios por maquinaria. Las guías oficiales
  de los fabricantes no se pueden redistribuir dentro de la app sin derechos
  ni coste, así que cada máquina del parque tiene su guía propia en local,
  sin conexión ni descarga: ajustes, técnica, músculos que trabaja y
  errores típicos en lenguaje llano, con contenido específico por tipo de
  máquina generado desde el catálogo (las 47 máquinas cubiertas, con tests).
  Botón «Guía» en la pantalla de Gimnasio, en cada ejercicio de la rutina y
  en el entrenamiento en vivo. Sin migración: el contenido vive en la app.
  Hecho 2026-12-16: catálogo seleccionable por cadena y marca. Presets por
  cadena según marcas declaradas (Fitness Park con club Aljub, Basic-Fit,
  Synergym, VivaGym, DreamFit y manual), cada máquina con ilustración por
  tipo —no foto oficial del fabricante— y marca «la tenemos / no la
  tenemos», material suelto con cantidad (mancuernas, discos, barras,
  gomas, kettlebells, cuerdas, cajón, banco, rack, suspensión, balón).
  Rutina, guías y sustituciones usan solo lo seleccionado.
  Hecho 2026-12-16: mapa de gimnasios pedido por Manu («añadir un mapa de
  los gym y demas, sería una pasada»). OpenStreetMap con osmdroid, sin coste
  ni clave de API, con atribución. Pines solo de clubes verificados en
  fuentes públicas el 2026-12-16 (dirección, horario y coordenadas de las
  webs oficiales y fichas públicas): 7 en Elche (Fitness Park Aljub,
  Synergym Altabix/Aljub/Carrús y Basic-Fit José García Ferrández/Costa
  Rica/Avinguda d'Alacant), 6 en provincia de Alicante (Fitness Park San
  Vicente, Synergym La Florida/Benalúa, VivaGym Plaza América/Conde
  Lumiares y DreamFit Vistahermosa) y DreamFit Valencia. Sin inventar
  clubes ni coordenadas: Fitness Park Luceros y los Basic-Fit de Alicante
  constan como clubes pero no entraron aún por no verificar su coordenada
  exacta. Filtro por cadena, «Cerca de mí» con ubicación aproximada
  opcional (nunca obligatoria) y orden por distancia; tocar un club lo pone
  como tu gimnasio aplicando el preset de su cadena y conservando el
  material suelto marcado. Ampliado el 2026-12-17 a las tres provincias de
  la Comunidad Valenciana: 25 clubes verificados (7 en Elche, 6 en provincia
  de Alicante, 12 en Valencia y Castellón de la Plana —Fitness Park Aqua,
  Camí de Montcada y El Cid, VivaGym Tres Forques y Clariano, Synergym
  Castellón Av. Valencia/Parque Ribalta/Universidad, VivaGym Castellón
  Estaciones y Basic-Fit Castellón Tàrrega Monteblanco y Avinguda de
  Barcelona—, cada uno con dirección, horario, coordenada exacta y ficha
  oficial comprobados ese día; sin coordenada verificada, un club no entra).
  El mapa filtra por cadena y por ámbito (Elche / Provincia de Alicante /
  Comunidad Valenciana) y enseña cuántos clubes se están mostrando.
  Pendiente ampliar a España entera con entradas verificadas, ciudad a
  ciudad; la estructura ya lo permite.
  Calidad completa premium, pedido por Manu el 2026-12-16: fotos de
  evolución a máxima resolución con FileProvider + TakePicture, sin
  resolución reducida.)

### Evolución, tests y controles

- Controles periódicos: peso, medidas, fotos de evolución (frente, perfil,
  espalda) con comparador antes/después y misma postura guiada.
- Tests de rendimiento: 1RM estimado y real, repeticiones máximas, tiempos;
  gráficas de evolución por ejercicio y por grupo muscular.
- Cambios físicos y estructurales por imagen: comparación visual guiada y,
  cuando la técnica por vídeo esté madura, ángulos/postura entre controles.
  Sin diagnósticos médicos: la app muestra cambios, no dictamina salud.
- Revisión con el entrenador IA: qué ha cambiado, qué se ha estancado y qué
  ajustar en rutina o dieta, siempre sobre los datos registrados.
  (Hecho el 2026-12-16, de cara a la prueba del lunes 2026-12-21: pantalla
  «Evolución» desde Herramientas con fotos frente/perfil/espalda desde
  cámara o galería guardadas solo en el almacenamiento interno del móvil
  —nunca se suben sin cuenta y consentimiento—, controles agrupados por
  fecha con el peso y las medidas de ese día o del último registro
  anterior, comparador antes/después lado a lado por vista con fechas,
  peso, medidas, días y cambio de peso, y tests de rendimiento por
  ejercicio desde las series efectivas: 1RM real si hay serie de 1
  repetición, 1RM estimado, repeticiones máximas y gráfica de evolución
  del 1RM estimado por día. Migración Room 12→13 sin pérdida, tests
  unitarios.
  Hecho el 2026-12-16 por la noche: comparación estructural por imagen
  entre controles de la misma vista —botón en el comparador
  antes/después; MediaPipe Pose en modo imagen sobre la foto privada
  con orientación EXIF respetada, sin que la foto salga del móvil—:
  inclinación de hombros, caderas y tronco, proporción hombros/cadera
  y lectura en lenguaje llano solo si el cambio supera el ruido de
  encuadre, con aviso de que postura/distancia mueven las cifras y sin
  diagnósticos. Sin cuerpo completo detectable, se dice en claro y no
  se inventa medida. Y rendimiento por grupo muscular: volumen
  efectivo, series, mejor 1RM estimado y gráfica de volumen por día
  por grupo principal (sin grupo conocido, «OTROS»). Tests unitarios
  de ambos.
  Hecho el 2026-12-16 por la noche: tests de tiempos en Evolución con
  cronómetro integrado en la app —cuenta atrás de 3 segundos para
  colocarse, pantalla que no se apaga mientras corre, vibración al
  arrancar y al parar, pausa y seguir— para plancha, plancha lateral,
  sentadilla isométrica en pared, puente de glúteo isométrico,
  dominada isométrica (barbilla sobre la barra), paseo del granjero
  con peso opcional y test personalizado con nombre libre (historial
  por nombre). Resultado en segundos con fecha de hoy y notas
  opcionales, también anotable a mano si se midió fuera; historial por
  test con mejor marca y su fecha, último resultado, cambio frente al
  anterior y frente a la mejor marca, gráfica de evolución y eliminar
  resultados, sin inventar comparativas con un solo registro. Guardado
  en local con migración Room 13→14 sin pérdida e incluido en la copia
  de seguridad completa (las copias antiguas sin estos tests se siguen
  pudiendo restaurar). Tests unitarios de formato de tiempo, mejor
  marca, evolución, validación y cronómetro. Pendiente: validación
  con fotos y tests reales en el gimnasio el lunes 2026-12-21.)

Orden: importación de rutina y mapeo de maquinaria entran en la Fase 1;
guías descargables y sustituciones rápidas, Fase 1-2; evolución con fotos y
tests, Fase 1-2; comparación estructural por imagen, Fase 3.

## Sistemas de salud y relojes (añadido 2026-12-13)

Objetivo: leer sueño, pasos, frecuencia cardíaca, entrenamientos y peso de
los sistemas que el usuario ya usa, y escribir los entrenamientos de GYM
para que aparezcan en su sistema de salud.

### Vía principal: Health Connect (Google)

Health Connect es el estándar de Android: Samsung Health, Fitbit, Garmin,
Polar, Withings y muchas apps ya escriben ahí. GYM leerá y escribirá en
Health Connect con permisos granulares por tipo de dato. Con eso queda
cubierta la mayoría de relojes sin integrar marca a marca.

### Huawei (reloj de Manu)

Huawei Health no sincroniza con Health Connect de forma oficial. Vías:
1. Puente de terceros (Health Sync): Huawei Health -> Health Sync ->
   Health Connect -> GYM. Funciona hoy; es app de pago tras prueba, decisión
   del usuario, no de la app.
2. Huawei Health Service Kit oficial: SDK/API con pasos, sueño, actividad y
   entrenamientos, pero exige registro de desarrollador, revisión manual de
   Huawei y límites iniciales de usuarios. Se valora en la Fase 3-4 si hay
   usuarios Huawei que lo justifiquen.
   (Adelantado el 2026-12-16 a petición de Manu: «Seguro que se puede
   desarrollar alguna app o algun conector para conectarlo nosotros» y «Sí,
   prepárame la solicitud a Huawei y el conector». Conector construido:
   OAuth HUAWEI ID con scopes de solo lectura (pasos, calorías, distancia,
   pulso, SpO2, estrés, peso, sueño), lectura REST de la nube de Huawei,
   tokens cifrados en el móvil, datos integrados en la tarjeta de salud y
   en el entrenador IA fusionados con Health Connect sin duplicar.
   Credenciales solo en local.properties; sin ellas la pantalla explica que
   falta la aprobación de Huawei y no finge funcionar. Solicitud preparada
   paso a paso en docs/huawei-health-service-kit.md: Manu solo acepta la
   verificación de identidad; revisión ~10 días hábiles, prueba hasta 100
   usuarios, nivel básico para particulares. En claro: Huawei solo comparte
   datos generados tras vincular la cuenta.)
3. Importación manual/exportación de datos como último recurso.

### Otras marcas

Garmin, Polar, Suunto, Coros, Strava y Withings tienen APIs oficiales con
OAuth; se añaden solo si Health Connect no cubre el dato que falta.

Orden: Health Connect en la Fase 1-2 (lectura de sueño/pasos/entrenos y
escritura de sesiones); puente Huawei documentado para Manu desde el
principio; Health Service Kit y APIs por marca, Fase 3-4 según demanda.
(Hecho el 2026-12-16: pantalla de salud con conexión a Health Connect y
permisos por tipo de dato —sueño, pasos, frecuencia cardíaca, peso y
entrenamientos—, tarjeta de salud en el inicio, escritura de las sesiones
de GYM en Health Connect al finalizar, degradación elegante con explicación
si Health Connect no está disponible o necesita actualización, y aviso en
claro de que Huawei Health no sincroniza oficialmente y la vía es un puente
de terceros tipo Health Sync, sin prometer sincronización directa. minSdk
sube a 26, mínimo que exige Health Connect.)

## Tests instrumentados de punta a punta (añadido 2026-12-17)

Manu preguntó si se comprueba el funcionamiento de la app de punta a punta
o solo que compila, y aprobó montar tests instrumentados. Hecho:

- `app/src/androidTest/java/com/gym/app/e2e/ArranqueAppE2ETest.kt`: la
  app real (MainActivity) abre en emulador y llega a acceso, onboarding
  o inicio sin caerse.
- `FlujosPrincipalesE2ETest.kt`: viaje completo tocando la interfaz real
  (navegación, ViewModels y Room reales; solo la autenticación es la
  simulada de desarrollo sin Supabase): entrar, onboarding, pantallas
  principales (Inicio, Calendario, Nutrición, Peso, Comunidad, Perfil),
  registrar agua (+250 ml) y adherencia (Cumple), crear una rutina a
  mano con un ejercicio nuevo, entreno en vivo registrando una serie de
  60 kg y finalizar hasta el resumen «¡Sesión completada!».
- `DatosE2ETest.kt`: importar una dieta desde un PDF real generado en el
  test (revisar borrador de 5 tomas y guardar), copia de seguridad
  exportar → codificar → decodificar → restaurar → volver a exportar sin
  perder registros, y agua y adherencia persistiendo en Room.
- `MigracionesRoomE2ETest.kt`: cadena completa de migraciones 5→14 sobre
  SQLite real con datos antiguos (perfil duplicado fusionado, orden de
  bloques, series antiguas como efectivas sin RPE, tablas nuevas).

La CI compila estos tests en cada `assembleDebug`
(`compileDebugAndroidTestKotlin` enganchado en `app/build.gradle.kts`).
Manu añadió el paso de emulador el 2026-12-17 (commit `7e640cb`); la
primera ejecución en emulador (run 50002788111) salió roja y se
corrigieron los tests sin debilitarlos: el login pulsaba la pestaña en
vez del botón, «Añadir rutina» es descripción de icono y no texto, con
catálogo vacío el editor abre directo en ejercicio nuevo, y la
navegación ya no enseña el dashboard un instante antes del onboarding.
La siguiente ejecución (run 50012552550) ya compiló todo, pero el
emulador no arrancó: «Timeout waiting for emulator to boot». Falta
habilitar KVM en el workflow antes del paso de emulador (paso que solo
Manu puede pegar, la app de Muse no tiene permiso de workflows):

```yaml
      - name: Habilitar KVM
        run: |
          echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules
          sudo udevadm control --reload-rules
          sudo udevadm trigger --name-match=kvm
```

Verificación del 2026-12-17 por la noche (commit `380f3b6`, mapa de la
Comunidad Valenciana, run 50107658229): la ejecución cerró en rojo solo
por el paso «Tests instrumentados en emulador» (17:02–17:13 UTC,
timeout de arranque sin KVM). Los pasos anteriores quedaron en verde y
demostrados en la API de GitHub: «Tests unitarios» success,
«Compilar APK debug» success y «Subir APK» success, con artefacto
`GYM-debug-apk` publicado (54,2 MB). Es decir: el bloque del mapa
compila, pasa los unitarios y genera APK; lo único sin ejecutar sigue
siendo el emulador hasta que Manu pegue el paso KVM de arriba. No hay
corrección de código pendiente por este rojo.

### Paso que Manu tiene que añadir a mano (una sola vez, 2 minutos)

1. Abre https://github.com/TakEl0/GYM/edit/muse/ci-android/.github/workflows/android.yml
2. Pega este paso al final del archivo, tal cual, con la misma sangría
   que los demás pasos (6 espacios antes de `- name:`):

```yaml
      - name: Tests instrumentados en emulador
        uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 34
          arch: x86_64
          profile: pixel_6
          script: sh gradlew connectedDebugAndroidTest --stacktrace
```

3. Pulsa «Commit changes» y acepta. Desde entonces cada subida ejecuta
   también los tests de punta a punta en un emulador Android 14, gratis
   (repo público), y el verde significará compilación + tests unitarios
   + flujos reales en emulador.

En claro: ni con emulador se prueba su móvil real (cámara en directo con
su cuerpo, Health Connect con su reloj, luz del gimnasio). Eso se valida
el lunes 2026-12-21 en Fitness Park Aljub; el emulador caza antes las
roturas de navegación, guardado y migraciones.

### Icono de la app (2026-12-17)

Manu eligió el icono chocolate y dorado: escudo MMG con pesa rusa.
Sustituye al vector anterior con icono adaptativo (fondo marrón
chocolate `#2F150E`, primer plano y monocromo con el escudo en la
zona segura; minSdk 26, no hacen falta mipmaps legacy). La imagen
fuente va en base64 en `app/src/main/icono/` porque la subida a
GitHub de Muse no admite binarios, y una tarea de Gradle la
decodifica a recurso generado al compilar. El nombre sigue siendo
MMG Performance.

### Rediseño premium como la maqueta (2026-12-17 por la noche)

Manu instaló el APK, comparó la app real con la maqueta ilustrativa que
se le había enseñado y pidió verla así de verdad. Rediseño aplicado sin
tocar datos ni funcionalidad, con la paleta de Manu en claro y oscuro
(oscuro azul mar casi negro `#06121E`, tarjetas `#0B1E30` con borde fino
`#1D3A52`, chocolate y verde militar de acento):

- Sistema visual compartido `DisenoPremiumGYM.kt`: cabecera de marca
  MMG PERFORMANCE, tarjetas premium, anillos y barras de progreso,
  chips y títulos de sección.
- Inicio: marca, saludo grande, hero con degradado marino-chocolate,
  métricas con icono en caja y barra semanal, accesos destacados
  chocolate/verde y herramientas con icono en caja.
- Entrenamiento en vivo: cabecera «Entrenamiento en vivo» con chip
  EN CURSO y cronómetro, héroe del ejercicio con grupo muscular y
  acceso a la guía (sin foto real de la máquina no se inventa ninguna:
  degradado de la paleta con la máquina real escrita), tabla de series
  serie/peso/reps/RPE con marca verde, botón «Máquina ocupada» marrón
  chocolate y descanso grande con anillo, pausa circular y ±15 s.
- Nutrición: marca y título grande, agua con anillo de porcentaje,
  cifra con miles (1.750 de 2.500 ml), restantes y botones +250/+500;
  tomas con icono por comida, kcal y proteína, y adherencia de colores
  (Cumple verde militar, Libre chocolate, No cumple rojo); macros con
  cifras grandes de kcal/proteína/grasa y barras redondeadas.
- Evolución: marca y título, comparador con etiquetas ANTES/DESPUÉS y
  fecha y peso sobre la foto, gráfica de peso corporal entre controles
  con su cambio, tarjetas de medidas actuales (cintura, pecho, brazo)
  con cambio frente al control anterior y tarjeta chocolate de mejor
  marca (1RM estimado). Solo datos reales: sin controles o sin series
  no se muestra nada inventado.
- La pantalla de acceso ya llevaba el escudo chocolate y dorado y la
  marca MMG Performance desde el commit `bc133b3`.

Verificación: commit `4c898ad`, CI
https://github.com/TakEl0/GYM/actions/runs/50149484365 con tests
unitarios, compilación del APK y artefacto `GYM-debug-apk` (51,8 MB)
en verde; el paso de emulador sigue rojo por timeout sin KVM, como
antes. Esto es compilación y tests, no prueba en móvil real: lo que
Manu vea al instalar este APK manda sobre la maqueta.

### Firma estable de los APK debug (2026-12-17 por la noche)

Manu instaló dos APK seguidos y Android le obligó a desinstalar entre
uno y otro («Aplicación no instalada» al actualizar). Causa: cada
runner de GitHub Actions genera una clave de firma debug nueva, así que
cada APK salía firmado con una clave distinta y Android no permite
actualizar una app con otra firma.

Arreglo sin coste y sin publicar ninguna clave privada en este repo
público:

- La clave de firma debug (keystore, alias `androiddebugkey`,
  contraseñas estándar de depuración) vive solo como secreto de
  GitHub Actions `GYM_DEBUG_KEYSTORE_BASE64` (el keystore en Base64).
- El workflow la inyecta como variable de entorno en el paso
  «Compilar APK debug» (y en el de emulador). Ese archivo solo lo
  puede tocar Manu: tiene que pegar una vez el bloque `env:` y crear
  el secreto en Ajustes → Secrets and variables → Actions.
- `app/build.gradle.kts` decodifica el secreto a `app/build/firma/`
  (nunca versionado) y firma el tipo debug con esa clave. En local se
  puede usar la misma clave con `GYM_DEBUG_KEYSTORE_PATH` en
  `local.properties`. Sin secreto ni ruta, cae a la firma debug por
  defecto y el proyecto compila igual.
- Es solo firma de depuración para probar en su móvil: la clave de
  publicación (release/Play) será otra, guardada aparte, y esta no
  debe reutilizarse para publicar.

Estado: configuración y documentación preparadas por Muse; falta el
único paso de Manu (crear el secreto con el valor que se le entrega
fuera del repo y pegar el bloque `env:` en el workflow). La primera
instalación con la firma nueva exigirá desinstalar una última vez la
versión firmada con la clave efímera anterior; desde ahí, cada APK
nuevo actualizará sobre el anterior conservando los datos.

### Premium en Agenda, Peso, Comunidad y Perfil; alias y barra (2026-12-18 por la mañana)

Bloque pensado para la prueba del lunes 2026-12-21 en Fitness Park
Aljub, sin depender de Supabase ni de los pegados pendientes de Manu
(secreto de firma, bloque `env` y KVM):

- Sistema premium extendido a las pantallas principales que quedaban
  planas: Calendario (en la barra, «Agenda»), Peso, Comunidad (en la
  barra, «Social») y Perfil llevan cabecera de marca MMG PERFORMANCE,
  título grande, tarjetas premium con borde fino, títulos de sección,
  estados vacíos cuidados y acentos chocolate/verde militar. Sin fotos
  reales no se inventa ninguna imagen.
- Alias de Perfil arreglado de verdad. Causa: guardar nombre y alias
  exigía el perfil de objetivos completo (peso, altura, edad, sexo,
  factor y objetivo), y el perfil que crea el registro nace sin esos
  datos, así que el guardado siempre era rechazado; además, sin nombre
  guardado no había campo donde escribirlo y el botón quedaba apagado
  sin explicación, y si el perfil aún no existía en local el botón no
  hacía nada visible. Ahora nombre y alias se guardan aunque falten los
  objetivos (que se siguen validando si están informados y siguen
  siendo obligatorios en su propio guardado), el campo de nombre se
  muestra siempre, borrar el alias no lo resucita al reemitir el perfil
  y la confirmación o el error se ven dentro de la pantalla. Tests
  nuevos del caso de uso y del ViewModel.
- Barra inferior sin cortes: con seis destinos, «Calendario» y
  «Comunidad» salían como «Calend…» y «Comuni…». En la barra se leen
  completas «Agenda» y «Social» (11 sp, una línea, sin puntos
  suspensivos); dentro de cada pantalla el título sigue siendo
  Calendario y Comunidad. Test de etiquetas cortas y distintas.
- Botones que no respondían, revisados en las pantallas tocadas:
  Comunidad generaba errores y éxitos que la pantalla nunca enseñaba
  (publicar, reaccionar o cargar fallaban en silencio), publicar sin
  texto no hacía nada visible y recargar acumulaba colectores. Ahora
  todo resultado se ve en pantalla, hay reintento, el diálogo explica
  si falta texto, publicar firma con el alias guardado y la propia
  pantalla dice en claro que la comunidad vive en el servidor y
  necesita sesión y conexión. Calendario gana botón «Hoy», resumen del
  mes, leyenda y error con reintento. Peso enseña guardado/error como
  aviso en pantalla. Perfil sin sesión identificada ya no acepta texto
  que se pierde: campos no editables y explicación.

Verificación: commit `631f4c9`, CI
https://github.com/TakEl0/GYM/actions/runs/50280876116 con tests
unitarios, compilación del APK y artefacto `GYM-debug-apk` (51,8 MB)
en verde. El paso de emulador, sin KVM, es el que en las ejecuciones
anteriores cerraba en rojo por timeout al arrancar; no se da por
ejecutado. Esto es compilación y tests unitarios, no prueba en móvil
real ni en emulador: lo que Manu vea al instalar este APK manda. Hasta que
Manu cree el secreto `GYM_DEBUG_KEYSTORE_BASE64` y pegue el bloque
`env`, esta instalación puede pedir desinstalar una vez más en vez de
actualizar encima.

### Premium en pantallas secundarias y respuesta visible (2026-12-18 por la tarde)

Bloque pensado para la prueba del lunes 2026-12-21 en Fitness Park
Aljub, cerrando el acabado de las pantallas que quedaban planas tras el
bloque de la mañana (Agenda, Peso, Comunidad y Perfil ya estaban):

- Rutinas, editor de rutina y tarjetas de rutina; Gimnasio, catálogo,
  mapa de gimnasios y guía de máquina; Sesiones y resumen de sesión;
  Importación PDF; Técnica grabada y en directo (sin tocar la lógica
  CameraX/MediaPipe ni los permisos); Salud, Entrenador, Copia de
  seguridad, Privacidad/datos y Lista de la compra llevan el sistema
  `DisenoPremiumGYM` (cabecera de marca MMG PERFORMANCE, título grande
  con subtítulo útil, tarjetas premium con borde fino, títulos de
  sección, chips y barras/anillos donde encajan), con la paleta del
  tema en claro y oscuro, sin colores en duro nuevos y sin fotos
  inventadas. El editor de rutina, que es un diálogo, lleva título
  grande sin duplicar la cabecera de marca; Técnica en directo tampoco
  la repite para no robar alto a la cámara.
- Respuesta visible en todas: éxito, error y validación se enseñan en
  la propia pantalla (`AvisoPremium`), con reintento donde aplica
  (incluido recrear la vista de cámara si el detector falla), y los
  botones deshabilitados explican por qué cuando la causa no es obvia
  (falta nombre, falta ejercicio, falta texto, guardando…). Estados
  de carga y vacíos cuidados, textos sin cortes razonables y
  `contentDescription` en los iconos pulsables que no la tenían.
- Bugs reales corregidos al paso: avisos de error/éxito que se
  pintaban después de listas a pantalla completa y quedaban fuera de
  la vista (Gimnasio, Sesiones, Lista de la compra y editor de
  rutina); guardar gimnasio/sesión sin confirmación y error que
  quedaba pegado; aplicar un club sin preset volvía en silencio; la
  calculadora 1RM convertía «80,5» en 805 kg (la coma decimal se
  filtraba) y dejaba el resultado viejo al cambiar las entradas;
  crear un ejercicio en el editor fallaba en silencio; «Entrenar» una
  rutina sin bloques llevaba a una sesión vacía; la duración del
  resumen se leía «75:00» en vez de «1 h 15 min»; abrir Play Store,
  vincular/desvincular Huawei y compartir la lista fallaban o no
  confirmaban nada; el resultado de importar solo salía en un aviso
  fugaz; el entrenador podía quedarse «cargando» para siempre si una
  lectura fallaba, y borrar un análisis de técnica fallaba en
  silencio. Tests unitarios nuevos de los ViewModels de Gimnasio,
  Sesiones, Entrenador y Técnica para estas confirmaciones y errores.

Verificación: commit `25cfbe4`, CI
https://github.com/TakEl0/GYM/actions/runs/50336294799 con tests
unitarios, compilación del APK y artefacto `GYM-debug-apk` (51,9 MB)
en verde; el paso de emulador sigue rojo por «Timeout waiting for
emulator to boot» sin KVM, como antes. En local no se pudo compilar
(no hay dependencias de Gradle en caché y la descarga de la
distribución falla), así que antes de subir solo constaban
comprobaciones estáticas. Esto es compilación y tests unitarios, no
prueba en móvil real ni en emulador: lo que Manu vea al instalar este
APK manda. Hasta que Manu cree el secreto
`GYM_DEBUG_KEYSTORE_BASE64` y pegue el bloque `env`, esta instalación
puede pedir desinstalar una vez más en vez de actualizar encima.

- Botón «Ver alternativas» en el catálogo de máquinas (pedido por Manu
  el 2026-12-18): cada tarjeta del catálogo enseña, reutilizando el
  motor de sustitución del entrenamiento en vivo, la misma máquina de
  otra marca libre en el parque marcado como «la tenemos» y ejercicios
  similares del mismo músculo ejecutables con las máquinas o el material
  marcados (barra/mancuernas exigen su material; peso corporal siempre).
  Sin marcas ni máquinas inventadas: si no hay alternativas con el
  parque actual, el diálogo lo dice y explica que marque lo que tengan.
  Tests unitarios nuevos del caso de uso del catálogo.

## Bloque de cierre para la prueba del lunes 2026-12-21 (2026-12-18, noche)

Auditoría en código del flujo completo de prueba (acceso, onboarding,
rutina, entreno en vivo, series, descanso, guía, máquina ocupada,
resumen, agua y adherencia) y del resto de pantallas, buscando botones
sin respuesta visible, fallos en silencio, textos cortados y roturas
evidentes. Sin depender de Supabase ni de los pegados pendientes
(secreto de firma, `env`, KVM). Corregido de verdad:

- **Serie con coma decimal**: el diálogo de serie filtraba la coma y
  «62,5» se guardaba como 625 kg. Ahora acepta coma o punto con un solo
  separador, valida con mensaje en el campo, limita a pesos plausibles
  y formatea con coma. El peso/altura objetivo del perfil también
  aceptan coma.
- **Entreno en vivo**: una serie registrada por error ya se puede
  eliminar desde su edición (antes solo editar); el diálogo solo se
  cierra si la serie se guardó; doble toque no duplica series ni
  finaliza dos veces, y si el resumen falla tras guardar, reintentar no
  repersiste la sesión; salir con series sin finalizar pregunta antes
  (también con el gesto atrás) y la barra inferior desaparece durante
  la sesión para no salir por un toque accidental; el descanso ya no
  crea uno fantasma con +15 s, restar hasta cero avisa, +15 s tras el
  aviso lo revive y el botón grande deja de ser un «Reanudar» muerto;
  nombres de ejercicio/máquina/rutina a dos líneas sin cortes, botones
  «Máquina ocupada»/«Registrar serie» sin texto aplastado, lista de
  sustituciones con scroll, carga con texto, error de carga fijo con
  reintento (antes decía que la rutina no tenía ejercicios) y resumen
  sin nombre aplastado por el 1RM. Aprender la máquina sustituta ya no
  falla en silencio.
- **Agua y adherencia**: guardar agua ya no traga el fallo, hay
  «Deshacer último vaso» para el toque accidental, rebalancear sin plan
  y marcar sin repositorio se explican, y el error de Nutrición se
  enseña arriba junto a los botones (antes al fondo, fuera de vista),
  con su «Vale» para descartarlo; el éxito de importar dieta también.
- **Acceso y onboarding**: una emisión de sesión ya no borra la
  contraseña que se está escribiendo ni apaga el «cargando» a mitad de
  login; cerrar sesión con fallo se dice; teclado con
  Siguiente/Entrar y campos bloqueados mientras carga. El onboarding
  espera a las preferencias reales (sin flash de inicio), y si guardar
  la elección falla se dice y se reintenta con lo elegido intacto.
- **Resto de pantallas**: ningún flujo de lectura (rutinas, gimnasio,
  lista de la compra, sesiones, peso/medidas, técnica, evolución,
  comunidad, nutrición, sesión en vivo) muere ya en silencio dejando
  «cargando» para siempre o datos viejos sin explicación; construir la
  PPL ya no se queda «construyendo» si guardar falla y confirma cuando
  guarda; doble toque no duplica guardar/duplicar/eliminar rutinas,
  generar la lista ni refrescar Salud, cuyo error de lectura se enseña.

Tests unitarios nuevos: `SesionActivaCierreTest` (error al cargar con
reintento, descanso al ajustarlo, doble toque, finalizar idempotente,
aprendizaje de máquina), `PesoSerieCierreTest` (coma decimal) y
`CierreFlujoPruebaTest` (agua/adherencia, acceso, rutinas, perfil).
Sin debilitar ningún test existente. La verificación es la CI de
GitHub (en local no compila); compila + unitarios no es prueba en el
móvil de Manu: eso lo decide su prueba del lunes en Fitness Park Aljub.

## Entreno que sobrevive a que la app se cierre (2026-12-18, noche)

Bloque de fiabilidad para la prueba del lunes 2026-12-21 en Fitness Park
Aljub, sin depender de Supabase ni de los pegados pendientes (secreto de
firma, `env`, KVM). El hueco: las series se guardaban en Room al
registrarlas, pero el hilo de la sesión (rutina, id de sesión,
cronómetro) vivía solo en memoria. Si Android mataba la app a mitad de
entreno —segundo plano, cámara de técnica, batería— las series quedaban
huérfanas, fuera del historial y sin forma de retomar.

- **Borrador local del entreno en vivo** (`BorradorSesionActiva` +
  `RepositorioBorradorSesionLocal`, SharedPreferences con `commit()`
  síncrono para sobrevivir a la muerte del proceso): se guarda al
  empezar y se actualiza con cada serie y cada sustitución por máquina
  ocupada. Guarda rutina, id de sesión, nombre, ejercicio actual,
  sustituciones aplicadas y el cronómetro como inicio + última
  actividad, para que el rato con la app cerrada no infle la duración.
- **Retomar tal cual**: entrar en la misma rutina reanuda la sesión con
  sus series, su cronómetro, su ejercicio actual y sus sustituciones
  reaplicadas (las series del sustituto siguen contando en el bloque),
  con aviso en pantalla «Entreno recuperado». Empezar otra rutina con un
  entreno sin terminar con series ya no lo pisa en silencio: se dice y
  se manda a Inicio a continuarlo o descartarlo. Sin series, se
  reemplaza sin bloquear. Si guardar el borrador falla, se avisa en
  pantalla y el entreno sigue.
- **Inicio enseña «Entreno sin terminar»** con rutina, series guardadas
  y antigüedad («hace 1 h»), botón «Continuar entreno» y «Descartar» con
  confirmación que borra las series de verdad (si quedaran huérfanas
  contarían como historial de un entreno tirado) y el borrador; si el
  descarte falla se dice en la tarjeta. Salir sin finalizar ya no asusta
  con perderlo: el diálogo dice que queda guardado para seguir luego.
  Finalizar limpia el borrador y el borrado total de privacidad también.
- **Cronómetros por marca de tiempo**, no contando ticks: total y
  descanso se calculan desde su inicio/fin, así que pantalla apagada o
  app en segundo plano no los descuadran; pausar congela el restante
  real y ±15 s mueve el fin real. La duración al finalizar sale de la
  marca de tiempo aunque el ticker llevara rato dormido. Además la
  pantalla se mantiene encendida durante el entreno en vivo y se
  restaura al salir.

Tests unitarios nuevos: `SesionRecuperableTest` (tiempo contado solo
hasta la última actividad, borrador al empezar, retomar con series y
cronómetro, otro entreno con series protegido, sin series reemplazado,
aviso si el borrador no se guarda, sustitución guardada y recuperada,
finalizar limpia con duración del cronómetro retomado, descartar borra
series y borrador, descanso por marca de tiempo con pausa y ajustes).
Sin debilitar ningún test existente. La verificación es la CI de GitHub
(en local no compila); compila + unitarios no es prueba en el móvil de
Manu: eso lo decide su prueba del lunes en Fitness Park Aljub. Hasta
que Manu cree el secreto `GYM_DEBUG_KEYSTORE_BASE64` y pegue el bloque
`env`, instalar puede pedir desinstalar una vez más perdiendo datos
locales, y sin el paso KVM el emulador seguirá rojo por timeout.

## Historial de verdad: domingo, semanas, detalle y borrado (2026-12-19)

Bloque de acabado/fiabilidad para la prueba del lunes 2026-12-21 en Fitness
Park Aljub, tras auditar el flujo completo. El hueco de mayor valor estaba al
final del flujo: el historial (Sesiones) solo enseñaba la semana actual, sin
detalle por sesión y sin poder borrar, y escondía un fallo real.

- **Fallo del domingo arreglado**: el repositorio Room convertía el día final
  del rango a las 00:00, así que una sesión del domingo después de medianoche
  desaparecía del historial y del contador de completadas (el fake de tests sí
  la incluía, por eso no saltó). Ahora el rango es inclusivo por días completos
  (`RangoSemanaSesiones.limitesEpoch`, cálculo puro con tests) y se usa igual
  en historial y en volumen semanal.
- **Semanas navegables**: flechas grandes (48 dp) para mirar semanas anteriores
  y volver a la actual; nunca se entra en una semana futura. La sesión más
  reciente va arriba y la fecha lleva la hora. Registrar a mano mirando una
  semana pasada vuelve a la actual para ver dónde ha caído la sesión.
- **Detalle por sesión**: tocar una sesión despliega sus series reales agrupadas
  por ejercicio en orden de ejecución (peso × reps con coma decimal,
  calentamiento marcado y fuera del volumen, RPE, mejor serie y volumen total).
  Una sesión registrada a mano sin series lo explica en vez de enseñar un hueco;
  si la lectura falla, el error se ve dentro de la fila y se reintenta tocando.
- **Eliminar sesión**: con confirmación, borra la sesión y sus series para que
  no queden huérfanas contando en récords y evolución; doble toque protegido,
  confirmación visible y error enseñado si falla. El borrado es local (no hay
  descarga de sesiones que la resucite; la copia remota no se toca).

Tests unitarios nuevos: `HistorialSesionesTest` (domingo incluido hasta el
último instante, no entrar en semana futura, detalle agrupado con volumen solo
de efectivas/mejor serie/RPE, sesión manual sin series, borrado con series sin
tocar otras sesiones, id vacío) y `SesionesHistorialViewModelTest` (orden
reciente primero, navegación de semanas con tope, desplegar/replegar detalle,
eliminar con confirmación, registrar desde semana pasada). Sin debilitar
ningún test existente. La verificación es la CI de GitHub (en local no
compila); compila + unitarios no es prueba en el móvil de Manu: eso lo decide
su prueba del lunes en Fitness Park Aljub.

## Agenda e Inicio de verdad: programación semanal real (2026-12-19)

Bloque de la mañana para la prueba del lunes 2026-12-21 en Fitness Park
Aljub. El hueco: las rutinas guardan sus días de semana en el editor, pero
Inicio y Agenda leían solo la tabla de entrenamientos importados
(Naturvitia). Sin importación, el lunes Inicio decía «Sin sesión», la
Agenda «Día de descanso» y «Esta semana» contaba todos los entrenos
completos de la historia sobre un total inventado.

- **Lógica pura `AgendaEntrenos`** (dominio, sin migración): cruza sesiones
  reales, rutinas previstas por día de semana (1 = lunes) y entrenamientos
  importados sin duplicar una sesión real con el mismo nombre y día.
  Semana lunes a domingo con el domingo incluido; sin rutinas previstas el
  total es lo ya hecho, nunca un «3/0» ni un denominador inventado.
- **Inicio**: «Hoy toca» sale de la rutina prevista hoy (o del importado
  de hoy como respaldo), marcada «Hoy · hecha» si ya hay sesión suya, con
  botón «Entrenar ahora» que lanza el entrenamiento en vivo de esa rutina.
  «Esta semana» cuenta sesiones reales de la semana sobre previstas.
- **Agenda**: puntos del mes para sesiones hechas, importados y previstas
  desde hoy (una prevista pasada sin registrar no se pinta como entreno);
  detalle del día con lo hecho primero (series y minutos reales), lo
  previsto sin registrar después («Previsto hoy» con botón «Entrenar
  ahora» solo hoy; en pasado, «sin registrar», sin afirmar que no entrenó)
  y lo importado que no duplique. Contadores del mes reales. Cambiar de
  mes o recargar Inicio ya no acumula colectores de meses viejos.
- La tabla de entrenamientos importados no se toca: queda para
  compatibilidad e importación. Sin Supabase y sin decisión nueva de Manu:
  los días ya los elige él en el editor de rutinas.

Tests unitarios nuevos: `AgendaEntrenosTest` (rutina del lunes como sesión
de hoy, semana con domingo incluido y sesiones fuera de semana fuera, sin
previstas sin denominador inventado, sesión de hoy marca hecha, día sin
duplicar importado, puntos sin pintar previstas pasadas) y
`AgendaInicioViewModelTest` (Inicio con rutina de hoy y semana real sin
importados; Agenda con prevista y sesión de hoy). Sin debilitar ningún
test existente. La verificación es la CI de GitHub (en local no compila);
compila + unitarios no es prueba en el móvil de Manu: eso lo decide su
prueba del lunes en Fitness Park Aljub. Siguiente hueco natural, turno de
tarde: registrar la comida real en Nutrición (hoy solo adherencia; el
backend de ingestas existe sin pantalla).

## Comida real de verdad en Nutrición (2026-12-19)

Bloque «Continua» para la prueba del lunes 2026-12-21 en Fitness Park
Aljub. El hueco: Nutrición solo permitía marcar la adherencia
(cumple/libre/no cumple); el repositorio de ingestas existía sin
pantalla, así que el resumen planificado frente a consumido y el
rebalanceo trabajaban siempre con cero consumido.

- **Sección «Lo que has comido hoy»** siempre visible, también sin
  dieta importada: totales del día (kcal y macros), lista de comidas
  registradas y borrado con confirmación en dos toques que recalcula
  totales y resumen.
- **Registro manual**: toma con chips (desayuno, almuerzo, comida,
  merienda, cena, post-entreno), nombre opcional, kcal obligatorias y
  macros opcionales, teclado decimal y coma decimal admitida («62,5»
  es 62.5, nunca 625). Validación pura en `RegistroComidaReal`:
  nada se guarda a medias y el motivo se dice en lenguaje llano.
- **Toma del plan con un toque**: «He comido esto: registrar como
  comida» en cada toma no registrada, con sus kcal y macros del plan;
  si esa toma ya está registrada no se duplica en silencio, se avisa.
- **Sellado de usuario al guardar**: el repositorio Room sella la
  ingesta con el usuario actual (o el local sin cuenta), porque la
  lectura del día filtra por ese id y con otro desaparecería de la
  pantalla nada más registrarla.
- Confirmación visible al registrar o borrar, anti doble toque y
  errores enseñados arriba, como el resto de la pantalla.

Tests unitarios nuevos: `ComidaRealNutricionTest` (coma decimal,
validación, momento del día, registro manual con totales sin plan,
inválida no guardada, borrado recalcula, toma del plan suma al
resumen y no se duplica, toma sin plan avisa). Sin debilitar ningún
test existente. La verificación es la CI de GitHub (en local no
compila); compila + unitarios no es prueba en el móvil de Manu: eso
lo decide su prueba del lunes en Fitness Park Aljub. Siguiente hueco
natural: peso y medidas con fecha en Evolución.

## Peso y medidas con fecha de verdad (2026-12-19)

Bloque autorizado por Manu para la prueba del lunes 2026-12-21 en
Fitness Park Aljub. El hueco: peso y medidas solo se podían guardar
con fecha de hoy, sin poder anotar un control pasado, corregir ni
borrar; y cada guardado de peso creaba un id nuevo, así que corregir
un día duplicaba el registro en vez de sustituirlo.

- **Selector de fecha del control** en Peso: hoy por defecto, flechas
  de día y de semana para anotar un día pasado y botón «Hoy»; nunca
  deja pasar de hoy. Peso y medidas se guardan en la fecha elegida.
- **Un registro por día**: el peso se guarda con id estable por
  usuario y fecha y borrando antes lo que hubiera ese día (incluidos
  duplicados antiguos); las medidas ya usaban id por fecha. Guardar
  otra vez un día lo corrige y la pantalla lo dice antes de guardar.
- **Validación pura** en `ControlCorporal`: fecha no futura, peso
  20-400 kg, grasa 1-75 %, medidas 10-300 cm y coma decimal («81,5»
  es 81.5, nunca 815). Nada se guarda a medias y el motivo se dice en
  lenguaje llano.
- **Borrado con confirmación en dos toques** de registros de peso y
  de controles de medidas, recalculando tendencia y cambios.
- **Historial de medidas completo** con fecha y valores por control
  y cambio de todas las medidas (cintura, pecho, brazo, muslo y
  cadera), no solo de cintura. Pesos y grasa con coma decimal.

Tests unitarios nuevos: `PesoMedidasFechaTest` (coma decimal, fecha
futura y rangos, id estable, anotar ayer y corregir sin duplicar,
fecha sin pasar de hoy, borrado de peso y de medidas, medida no
numérica sin guardar a medias y cambios de todas las medidas). Sin
debilitar ningún test existente; solo se actualizó el mensaje de
error de peso cero al nuevo mensaje de rango, más claro. La
verificación es la CI de GitHub (en local no compila); compila +
unitarios no es prueba en el móvil de Manu: eso lo decide su prueba
del lunes en Fitness Park Aljub.

## Nutrición con fecha de verdad (2026-12-19, tarde)

Bloque para la prueba del lunes 2026-12-21 en Fitness Park Aljub, en la
misma línea que peso y medidas con fecha de esta mañana. El hueco:
Nutrición estaba fijada a hoy, así que el agua, la adherencia o la comida
que se te olvidaba anotar ayer ya no se podía corregir y la semana
quedaba falseada.

- **Selector de día** en Nutrición: hoy por defecto, flechas de día y de
  semana para ir a un día pasado y botón «Hoy»; nunca deja pasar de hoy
  (lógica pura `FechaNutricion` con tests). La pantalla dice en claro en
  qué día caerá lo que anotes.
- **Todo el día mirado, no solo una parte**: agua (con deshacer del último
  vaso de ese día), adherencia por toma, plan importado de ese día,
  comida real con sus totales y resumen planificado frente a consumido
  pasan a ser los del día elegido; los títulos dejan de decir «de hoy»
  cuando miras un día pasado. El resumen semanal es el de la semana del
  día mirado, no siempre la actual.
- **Agua por fecha sin migración**: cada registro ya guardaba su instante;
  un día pasado se anota a mediodía de ese día y entra en su total sin
  tocar el de hoy. Fecha futura rechazada en el repositorio.
- **Rebalanceo solo hoy**: en un día pasado no hay tomas que queden, y la
  pantalla lo dice en vez de proponer ajustes sin sentido. La importación
  de dieta en PDF sigue anclada a hoy de verdad, como hasta ahora.
- Cambiar de día cancela los colectores del día anterior antes de
  relanzar: un día viejo no pisa los datos del nuevo ni se acumulan
  colectores al navegar.

Tests unitarios nuevos: `NutricionFechaTest` (mover la fecha nunca pasa
de hoy, anotar ayer no toca hoy en agua/adherencia/comida y deshacer
deshace lo de ayer, resumen semanal de la semana del día mirado y
rebalanceo solo hoy). Sin debilitar ningún test existente. La
verificación es la CI de GitHub (en local no compila); compila +
unitarios no es prueba en el móvil de Manu: eso lo decide su prueba del
lunes en Fitness Park Aljub.

## Sesión manual con fecha de verdad (2026-12-19, noche)

Bloque «Siguiente» para la prueba del lunes 2026-12-21 en Fitness Park
Aljub y el APK del domingo 20. El hueco: el registro manual de sesiones
estaba fijado a hoy, así que un entreno olvidado solo podía anotarse
falseando hoy, su semana y la Agenda; y series o duración con un cero
de más se guardaban tal cual.

- **Diálogo con día elegible**: hoy por defecto, botones grandes de
  −7/−1/+1/+7 días y botón «Hoy»; nunca pasa de hoy (lógica pura
  `RegistroSesionManual` con tests). La pantalla dice en claro en qué
  día y semana caerá. Mirando una semana pasada, el diálogo abre en su
  domingo y el estado vacío ofrece «Registrar entreno de esa semana».
- **Desde la Agenda**: una rutina prevista pasada sin registrar y un
  día de descanso pasado o de hoy llevan botón «Registrar entreno de
  ese día», que abre Sesiones con la fecha y el nombre ya puestos.
- **Guardado en su día**: hoy conserva la hora real; un día pasado se
  anota a mediodía de ese día, sin inventar una hora. Al guardar se
  navega a la semana del día elegido y la confirmación dice «ayer» o
  «el 12 dic», para que la sesión se vea donde ha caído.
- **Validación en claro**: fecha futura, más de 300 series o más de
  720 minutos se rechazan enseñando el motivo, en el diálogo y en el
  ViewModel; nada se guarda a medias. Nombre vacío se guarda como
  «Entreno manual» en vez de perder el registro.

Tests unitarios nuevos: `SesionManualFechaTest` (mover la fecha nunca
pasa de hoy, validación de futuro y cifras imposibles, mediodía en día
pasado y hora real hoy, registrar ayer y hace diez días navegando a su
semana, futuro y series imposibles sin guardar). Sin debilitar ningún
test existente. La verificación es la CI de GitHub (en local no
compila); compila + unitarios no es prueba en el móvil de Manu: eso lo
decide su prueba del lunes en Fitness Park Aljub.
