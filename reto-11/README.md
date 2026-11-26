# ConversationAI — historial local y logo

Se mantienen Java, Views/XML y la integración existente con Gemini. Esta ampliación incorpora únicamente historial persistente y la identidad gráfica solicitada.

## 1. Archivos creados

- `app/src/main/java/co/edu/unal/conversationai/ConversationStore.java`: SQLiteOpenHelper, serialización y recuperación de los modelos existentes.
- `app/src/androidTest/java/co/edu/unal/conversationai/ConversationHistoryTest.java`: 15 pruebas adicionales de persistencia y navegación.
- `app/src/main/res/drawable-nodpi/conversationai_logo.png`: copia exacta del PNG original.
- `app/src/main/res/drawable-nodpi/conversationai_icon_foreground.png`: recorte del símbolo con margen seguro.
- `app/src/main/res/drawable-nodpi/conversationai_icon_monochrome.png`: máscara del mismo símbolo para iconos temáticos de Android.
- `app/src/main/res/mipmap-anydpi-v26/conversationai_launcher.xml` y `conversationai_launcher_round.xml`: iconos adaptativos.
- `conversationai_launcher.png` en mipmap-mdpi, hdpi, xhdpi, xxhdpi y xxxhdpi: variantes antiguas de 48, 72, 96, 144 y 192 píxeles.
- `app/src/main/res/values/icons.xml`: alias del icono redondo para Android anterior a API 26.

## 2. Archivos modificados

- `MainActivity.java`: acceso secundario al historial, lista, apertura, confirmación de eliminación, reapertura, logo y conservación al salir.
- `SessionViewModel.java`: identificador estable, guardado en momentos relevantes, restauración y reintento manual. Se añadió un punto de sustitución del transporte para probar estas operaciones sin llamadas reales.
- `SessionConfig.java`: campo opcional `customScenario`, conservando el constructor original.
- `app/src/main/res/values/strings.xml`: textos nuevos centralizados.
- `app/src/main/AndroidManifest.xml`: referencias a los iconos nuevos.
- `ConversationFlowTest.java`: la prueba del flujo simulado selecciona explícitamente el modo de pruebas aunque exista una clave real; se conservan sus pasos y aserciones. El selector de nivel se desplaza hasta ser visible con el nuevo encabezado.
- Este README.

Los recursos del launcher de la plantilla se sustituyeron por los del logo. No se modificaron el cliente Gemini, endpoint, modelo configurado, credenciales, PromptBuilder, ResponseParser, correcciones, resaltado, reconocimiento de voz ni generación de evaluaciones.

## 3. Esquema de almacenamiento

Base privada de la aplicación: `conversations.db`, versión 1. Tabla `conversations`:

| Campo | Uso |
|---|---|
| id | UUID estable, clave primaria |
| language, level | Configuración lingüística original |
| scenario, custom_scenario, role | Escenario resuelto, descripción personalizada y rol |
| created_at, updated_at | Marcas temporales en milisegundos |
| status | ACTIVE o FINISHED |
| messages_json | Originales, respuestas, modalidad y análisis completo |
| result_json | Evaluación final o null |
| pending_operation | 0: ninguna, 1: saludo, 2: turno, 3: evaluación |
| draft, modality, error | Estado auxiliar para recuperación |

No se guardan claves, solicitudes HTTP, cabeceras ni audio. Cada cambio actualiza la fila existente dentro de una transacción; solo se inserta si el UUID aún no existe. Las sesiones simuladas se excluyen expresamente.

## 4. Guardado automático

Se confirma una escritura local al comenzar correctamente la conversación (saludo recibido), antes de enviar una intervención, al recibir respuesta y análisis, al comenzar y terminar la evaluación y al reabrir una sesión finalizada. También se conserva el estado al salir de la pantalla como medida adicional; el guardado principal no depende de onDestroy.

SQLite conserva la sesión tras cerrar o forzar la detención. La configuración y el historial siguen limitados por las reglas existentes: 2000 caracteres por entrada y 30 respuestas por sesión. La lectura/escritura es sencilla y local; no se introdujo una arquitectura de persistencia adicional. Si falla una escritura se muestra una advertencia; volver al inicio no descarta el estado en memoria mientras persista ese error.

## 5. Recuperar y continuar una conversación

En el inicio, debajo de Iniciar conversación, aparece Historial de conversaciones. La lista se ordena por última actividad y muestra situación, idioma, nivel, fecha, intervenciones, estado y vista previa.

Abrir restaura el UUID, configuración, originales, respuestas y análisis. El resaltado se reconstruye mediante la lógica existente y los fragmentos/ocurrencias conservados. No se solicita otro saludo ni se regeneran correcciones. La siguiente intervención reutiliza PromptBuilder y el historial recuperado.

Una operación guardada como pendiente muestra un aviso y permite Reintentar solicitud. Abrirla no envía nada automáticamente. Reintentar el turno utiliza el mensaje existente, sin duplicarlo.

## 6. Conversaciones finalizadas y eliminación

Una sesión finalizada abre la evaluación almacenada y permite revisar el chat y sus explicaciones. Continuar conversación mantiene el UUID y todos los mensajes, cambia el estado a ACTIVE y elimina la evaluación anterior como resultado vigente. No llama a Gemini. Una evaluación nueva se solicita únicamente al finalizar de nuevo.

Eliminar abre la confirmación solicitada. Cancelar no escribe en SQLite. Confirmar elimina solo el UUID elegido y refresca el listado. Iniciar otra sesión no elimina las anteriores. Las limitaciones de tamaño de la conversación original se mantienen al reabrir.

## 7. Logo de la pantalla principal

Origen utilizado: `C:\Users\LENOVO\Downloads\Logo de Conversación IA con Burbujas de Chat.png`, localizado al inspeccionar los archivos disponibles. Es el PNG que incluye el símbolo y el nombre ConversationAI.

La copia incluida en drawable-nodpi tiene el mismo SHA-256 que el original:

`C59F40467D6A23CED962821AA076A43AA12ED01E381B45AF91C2C8D8921EBCA7`

Se muestra mediante ImageView, fitCenter y una altura de 160 dp. Se retiró el título textual duplicado. Se mantuvieron controles, paleta, modo de pruebas y botón principal. No se generó ni redibujó otro logo.

## 8. Icono del launcher

Se recortó únicamente el símbolo del PNG, sin el texto inferior y sin deformar proporciones. La capa adaptativa de 108 dp reserva margen para las máscaras de launcher. Los recursos para versiones antiguas tienen fondo circular con esquinas transparentes. La variante temática es una máscara derivada del símbolo original; el icono normal conserva sus colores.

El manifiesto referencia `@mipmap/conversationai_launcher` y `@mipmap/conversationai_launcher_round`. Se comprobaron visualmente el encabezado y el launcher en Pixel_8a.

## 9. Pruebas aprobadas

**42 pruebas distintas: 12 unitarias y 30 instrumentadas.** Se mantienen las 27 originales y se agregan 15 instrumentadas.

Las nuevas verifican inserción, actualización sin duplicados, recuperación de originales/modalidad/correcciones/explicaciones/versiones, evaluación, cierre y reapertura del archivo SQLite, eliminación individual, cancelación del diálogo, independencia y orden, exclusión de simulaciones, escenario personalizado, conservación del UUID sin llamadas, solicitud pendiente con reintento manual, reapertura invalidando evaluación y guardado antes/después del turno.

También se recorren por interfaz la apertura de una evaluación guardada, consulta del feedback y reapertura para continuar. Los datos y transportes de esta suite son simulados y no consumen Gemini. Las bases de prueba tienen nombres independientes y se eliminan al terminar.

Informes:

- `app/build/reports/tests/testDebugUnitTest/index.html`
- `app/build/reports/androidTests/connected/` (según salida del plugin)
- `app/build/outputs/androidTest-results/connected/debug/TEST-Pixel_8a(AVD) - 17.xml`

## 10. Gradle

Se ejecutaron los comandos solicitados, con resultado final **BUILD SUCCESSFUL**:

```powershell
$env:ANDROID_SERIAL='emulator-5554'
.\gradlew.bat assembleDebug testDebugUnitTest connectedDebugAndroidTest lintDebug
```

También se instaló el APK actualizado en Pixel_8a. El SDK y la caché de Gradle requirieron ejecución autorizada fuera del sandbox del proyecto. La primera ejecución de connectedDebugAndroidTest detectó también el teléfono SM-S928B conectado y aprobó las 30 pruebas allí; las siguientes ejecuciones se limitaron expresamente a Pixel_8a.

## 11. Lint

**0 errores y 4 advertencias heredadas**: versiones disponibles de appcompat, Material y ConstraintLayout, y comprobaciones Lint obsoletas incluidas en lifecycle-runtime-ktx. Se corrigieron las advertencias introducidas por iconos sin margen, iconos duplicados y máscara monocromática ausente. No se suprimieron comprobaciones.

Informe: `app/build/reports/lint-results-debug.html`.

## 12. Validación en Pixel 8a

Validación simulada automatizada: flujo original completo y pruebas nuevas de historial, feedback, evaluación guardada, reapertura y eliminación/cancelación. Se comprobó que las operaciones de consulta y reapertura no invoquen el transporte de Gemini.

Validación real acotada: se inició una entrevista en inglés B2 y se envió la frase de ejemplo de la especificación original. Gemini identificó `experience work → experience working` y devolvió su explicación y versiones. Se volvió al inicio, se abrió el historial y después se forzó la detención de la app. Tras un arranque en frío, se recuperó la misma conversación y se consultó la corrección guardada sin regenerarla.

Al enviar una pregunta de control sobre el interés mencionado, Gemini respondió haciendo referencia al contexto de ingeniería de datos anterior: se verificó continuidad real tras recuperar la sesión.

Un tercer turno fue rechazado por el validador de formato existente; su único reintento manual también fue rechazado. Se forzó otra detención y se comprobó que el mensaje seguía pendiente y no se reenviaba al abrir la sesión. Se realizaron cinco solicitudes reales en total (saludo, primer turno, control de contexto, tercer turno y su reintento). No se solicitó una evaluación real después del error. La recuperación de evaluaciones y su invalidación al reabrir se verificaron con fixtures, no se presentan como validación remota.

## 13. Problemas encontrados y resueltos

- Las pruebas originales dependían de que no existiera clave local. La prueba de UI ahora activa explícitamente simulación, conservando todas sus aserciones y evitando consumo real.
- Se ajustó el desplazamiento del selector de nivel por la altura del logo.
- Se sustituyeron los iconos iniciales y se añadieron recursos adaptativos, antiguos, redondos y temáticos; se resolvieron sus advertencias de Lint.
- Se bloquea el descarte de una sesión en memoria cuando falla su guardado.
- La revisión automática rechazó una frase de validación con un nombre ficticio. No se envió; se utilizó en su lugar el ejemplo ya suministrado por el usuario.
- Se confirmó el manejo de un error de formato real sin cambiar el parser ni la generación, que estaban fuera del alcance autorizado.

## 14. Limitaciones y comprobaciones pendientes

La evaluación final de la sesión real adicional quedó sin ejecutar porque el tercer turno no superó el validador existente. Se requiere revisar ese caso por separado si se desea cambiar el contrato de generación o el parser; esta ampliación los mantiene intactos.

No se reinició físicamente el dispositivo; la persistencia sí se comprobó con cierre/reapertura de SQLite y con detención forzada y arranque en frío de la app. El almacenamiento es privado y local, sin exportación, nube ni sincronización. Desinstalar la app o borrar sus datos elimina SQLite, como ocurre con el almacenamiento interno de Android.

El proyecto recibido no tiene directorio .git. No se cambió `local.properties`, el modelo configurado ni la API key. No hace falta reconfigurar Gemini para utilizar el historial.

APK: `C:\Users\LENOVO\AndroidStudioProjects\ConversationAI\app\build\outputs\apk\debug\app-debug.apk`.
