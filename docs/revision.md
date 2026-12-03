# Revisión técnica de IDE21

Se revisó el código fuente, la configuración de NetBeans y Ant, el manifiesto, las reglas de exclusión y los artefactos versionados en el commit `60cc7f85b4195ef6dd2360fb60e32a9abef9869f`. El proyecto original contiene cinco clases Java y funciona como una aplicación local de consola, con autenticación y cuatro operaciones sobre reservas.

## Hallazgos y correcciones

| Área | Comportamiento en el proyecto base | Solución en el ejecutable distribuido |
| --- | --- | --- |
| Arranque | La configuración de Ant apunta a una clase ausente. La compilación de las cinco fuentes y la ejecución de un JAR con esa clase principal confirmaron el fallo de inicio. | `scripts/verificar.sh` compila con el JDK 21 y genera desde fuentes un JAR con `ide21.Aplicacion` como clase principal. |
| Lectura de consola | La autenticación, el menú y las operaciones abren lectores independientes sobre la misma entrada. Las opciones no numéricas y el fin de la entrada pueden interrumpir el programa con excepciones. | Una sola lectura controla el diálogo. Una opción inválida vuelve al menú y el fin de la entrada cancela cualquier operación incompleta. |
| Capacidad e identidad | Un arreglo limita el registro a 100 entradas. Editar o borrar por código del estudiante selecciona la primera coincidencia. | El almacenamiento admite listas de tamaño variable. Cada reserva tiene un identificador estable que se muestra en el listado, y un estudiante puede tener varias reservas. |
| Disponibilidad | Cualquier fecha o turno pasa al registro, incluso si la misma cancha ya está ocupada. | Las fechas se validan contra el calendario y el turno tiene dos valores. Se comprueba la unicidad de cancha, fecha y turno al crear, editar, importar y cargar. Para comparar canchas se normalizan mayúsculas, espacios y composición Unicode. |
| Persistencia | Crear solo modifica la memoria. Actualizar y eliminar escriben `venta.txt`, pero el inicio nunca lo lee y un fallo de escritura puede ir seguido de un mensaje de éxito. | El JAR carga `reservas.tsv` al abrir una sesión y guarda cada cambio en UTF‑8. Prepara la nueva versión en el mismo directorio y la instala con un reemplazo atómico. La memoria y el mensaje de éxito se actualizan después del reemplazo. |
| Concurrencia | Dos sesiones pueden escribir en el mismo archivo de salida por separado. | La sesión adquiere un bloqueo de archivo para cada directorio de datos. Una segunda sesión recibe un error y sale. |
| Credenciales | La versión histórica incluye una contraseña fija en el código versionado. | El JAR distribuido pide las credenciales configuradas por el operador, oculta la contraseña en terminal interactiva y sale tras tres intentos fallidos. La credencial histórica sigue en las fuentes originales conservadas. |
| Compatibilidad | `venta.txt` guarda una representación de texto sin escapes. | El importador conserva los apóstrofos normales y valida el lote completo antes de escribir. Rechaza las filas ambiguas, inválidas o en conflicto, y conserva el archivo de origen. |
| Entrega | El repositorio incluye archivos `.class`, un manifiesto auxiliar y un archivo con reglas de exclusión bajo otro nombre. | El JAR se construye aislado de los binarios históricos. El nuevo `.gitignore` excluye artefactos generados y los archivos de datos predeterminados. GitHub Actions ejecuta las pruebas y publica el JAR comprobado y su suma SHA-256 al crear una etiqueta `v*`. |

## Verificación

`bash scripts/verificar.sh` compila con advertencias tratadas como errores y prueba el JAR como un proceso independiente. Incluye inicio de sesión, recuperación de entradas inválidas, altas múltiples, edición y eliminación por identificador, reapertura con datos persistentes, fechas inválidas, conflictos de horario, fin de entrada, importación, bloqueo entre procesos y fallo en el reemplazo de datos.

La aplicación opera sobre un directorio local con soporte de bloqueo de archivos y reemplazo atómico. Conserva el código del estudiante al actualizar y usa el mismo identificador de reserva a lo largo de su ciclo de vida. Los archivos antiguos permanecen en Git, y el ejecutable de la versión se construye únicamente con la nueva aplicación.
