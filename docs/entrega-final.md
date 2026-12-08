# Pruebas y operación de StockFlow

Registro del trabajo realizado el 7 de diciembre de 2026. Incluye las pruebas, la ejecución local, el monitoreo y la recuperación de datos comprobados durante la preparación de la entrega.

## 1. Pruebas y seguridad

Se ejecutaron **111 casos: 33 unitarios y 78 de integración**, sin fallos, errores ni omisiones. Después de incorporar Actuator y sus reglas de acceso, los 111 casos existentes volvieron a aprobar.

Las pruebas usan JUnit, Mockito, Spring Boot Test y MockMvc. Las unitarias comprueban lógica con dependencias simuladas; las de integración trabajan con MySQL en `stockflow_test`. Hibernate crea y elimina sus tablas mediante `create-drop`. Ese perfil nunca debe apuntar a `stockflow_db`.

| Comprobación | Resultado |
|---|---|
| Capacidad de pasajeros, importes y registros inactivos | Los casos válidos se aceptaron y los inválidos se rechazaron. |
| Pagos, movimientos y cierres de Caja | Se comprobaron saldos, diferencias y rechazo de cobros sin caja operativa. |
| Encomiendas | Se verificaron asignación, despacho, seguimiento, cobro y entrega. |
| Reportes | Se comprobaron fechas, totales, paginación y contenido del Excel. |
| Roles, CSRF y campos protegidos | Se rechazaron las solicitudes no permitidas incluidas en las pruebas. |
| Operaciones simultáneas | Se verificaron los casos de duplicación y consistencia previstos en las pruebas. |

El archivo [resultados-pruebas.txt](evidencias/pruebas-2026-12-07/resultados-pruebas.txt) reúne el contenido de los 11 informes de Maven, identificado por clase y sin modificar sus cifras ni tiempos. Las comprobaciones manuales de Actuator se describen en la sección 3 y no se suman a esos 111 casos.

En Chrome también se consultó el reporte del 1 al 7 de diciembre: tres salidas, S/ 30,00 pagados y S/ 0,00 pendientes. El Excel abrió y conservó las referencias #19, #18 y #17. Esto complementa las pruebas de servidor; no constituye una revisión completa de la interfaz.

## 2. Ejecución local

El entorno comprobado fue Windows, Java 21 y MySQL 8.0.46. La aplicación se ejecuta en Windows con el Tomcat integrado de Spring Boot; Ubuntu WSL se utiliza para cron.

La configuración está en `src/main/resources/application.properties`. La base principal es `stockflow_db`. La contraseña MySQL se obtiene de `DB_PASSWORD`; `APP_ADMIN_PASSWORD` interviene al inicializar la cuenta administrativa, pero no cambia una contraseña ya registrada. No guardar sus valores en Git.

Con MySQL disponible, `stockflow_test` preparada y las variables configuradas, ejecutar desde PowerShell en `C:\StockFlow`:

```powershell
.\mvnw.cmd package
```

El comando compila, ejecuta las pruebas y construye el JAR. Para arrancarlo:

```powershell
java -jar .\target\stockflow-0.0.1-SNAPSHOT.jar
```

Abrir `http://localhost:8080` y mantener la terminal abierta. `Ctrl+C` detiene la aplicación. Se comprobaron el arranque en el puerto 8080, el inicio de sesión y la consulta y descarga de reportes. La ejecución demostrada es local; no se ha comprobado un servidor remoto, HTTPS ni ejecución como servicio.

## 3. Monitoreo

Actuator expone salud y métricas. La configuración utilizada es:

```properties
management.endpoints.web.exposure.include=health,metrics
management.endpoint.health.show-details=when-authorized
management.endpoint.health.roles=ADMINISTRADOR
logging.structured.format.file=ecs
```

`SecurityConfig.java` restringe `/actuator` y `/actuator/**` al rol `ADMINISTRADOR`. Se comprobó el acceso del administrador, la redirección al login sin sesión y el rechazo HTTP 403 con una cuenta de rol `OPERATIVO`. La cuenta temporal se eliminó después de la comprobación.

| Consulta | Muestra observada | Interpretación |
|---|---|---|
| `/actuator/health` | Estado general y MySQL `UP` | Los componentes consultados estaban disponibles. |
| `/actuator/metrics/jvm.memory.used` | 200 631 200 bytes, unos 191,3 MiB | Memoria usada entre heap y nonheap, no consumo total de la laptop. |
| `/actuator/metrics/http.server.requests` | 12 solicitudes y 0,41435 s acumulados | Promedio de 34,5 ms, mezclando rutas y redirecciones. |

Estas muestras se tomaron antes del último reinicio. No son una prueba de carga ni representan el tiempo completo de apertura en Chrome.

Logback escribe en `logs/stockflow.log`. Las entradas nuevas usan ECS JSON con fecha, nivel, clase, proceso y mensaje; las anteriores conservan texto. Se configuró rotación por fecha y tamaño de 10 MB, hasta 14 períodos diarios y un límite de 100 MB para archivos archivados. Las horas JSON terminadas en `Z` están en UTC; en Perú corresponden a cinco horas menos.

### Procedimiento de revisión

- Al arrancar: revisar salud y conexión MySQL.
- Cada 15 minutos durante una sesión supervisada: comparar salud, memoria y tiempos de una misma ruta en condiciones similares.
- Ante un estado `DOWN` o falta de respuesta: revisar el proceso, MySQL y los logs.
- Ante crecimiento sostenido de memoria, `WARN` o `ERROR`: investigar la causa y registrar hora, síntoma, acción y resultado de la corrección.

La revisión de métricas es manual. No se han configurado alertas ni muestreo automático.

## 4. Respaldos y recuperación

El [script de respaldo](../scripts/respaldo.sh) usa `mysqldump.exe` de MySQL 8.0 desde Ubuntu WSL. Copia `stockflow_db` a `C:\StockFlow\backups`, con fecha y hora en cada nombre. Genera primero un archivo `.partial`, comprueba que no esté vacío y contenga el marcador de finalización, y entonces lo renombra y registra `RESPALDO_OK`.

La cuenta `stockflow_backup@localhost` tiene `SELECT`, `SHOW VIEW` y `TRIGGER` únicamente sobre `stockflow_db`. El perfil local `stockflow-respaldo` guarda sus credenciales fuera del script. Para configurar ese perfil en este equipo, desde Ubuntu:

```bash
'/mnt/c/Program Files/MySQL/MySQL Server 8.0/bin/mysql_config_editor.exe' set --login-path=stockflow-respaldo --host=127.0.0.1 --user=stockflow_backup --password
```

La cuenta debe existir con esos permisos. El comando solicita su contraseña y guarda un perfil ofuscado del usuario de Windows; ese archivo no debe publicarse. Las rutas del script dependen de la instalación de este equipo.

Para generar una copia manual y consultar el registro automático:

```bash
bash /mnt/c/StockFlow/scripts/respaldo.sh
tail -n 5 /mnt/c/StockFlow/backups/cron-respaldos.log
```

### Programación y seguimiento

El crontab de `usuarioemerson` contiene:

```cron
0 18 * * * /bin/bash /mnt/c/StockFlow/scripts/respaldo.sh >> /mnt/c/StockFlow/backups/cron-respaldos.log 2>&1
```

El horario es diario a las 18:00, zona `-05`. Cron ejecutó correctamente una copia a las **13:25:01** durante la prueba cada cinco minutos. Después se cambió a la frecuencia diaria; su primera ejecución aún no se ha comprobado.

Windows debe estar encendido y despierto, Ubuntu activo y MySQL disponible. No se configuró el inicio automático de WSL ni la recuperación de horarios omitidos. Después de cada ejecución, revisar el registro y el archivo indicado. Si falla, comprobar conexión, perfil y espacio disponible, corregir la causa y repetir el script.

### Restauración comprobada

Se restauró `stockflow_db_20261207_125014.sql` en la base independiente `stockflow_restauracion_prueba`. Desde una sesión del cliente MySQL conectada a esa base se ejecutó:

```sql
SELECT DATABASE();
SOURCE C:/StockFlow/backups/stockflow_db_20261207_125014.sql;
SHOW TABLES;
```

Se recuperaron 11 tablas. La comparación con la principal dio estos recuentos:

| Tabla | Principal | Restaurada |
|---|---:|---:|
| salidas | 16 | 16 |
| encomiendas | 7 | 7 |
| caja_movimientos | 21 | 21 |
| conductores | 24 | 24 |
| vehiculos | 20 | 20 |

La importación y los recuentos confirman esta recuperación básica, pero no prueban igualdad completa de contenido ni el funcionamiento de la aplicación sobre la copia. Ante un incidente, restaurar primero en una base separada y verificarla antes de decidir cambios en la principal. Conservar siempre una copia previa.

## 5. Observaciones pendientes

- Sustituir el usuario MySQL `root` de la aplicación por una cuenta con permisos limitados; revisar también `ddl-auto=update` antes de trabajar con datos reales.
- Revisar la advertencia de `AuthenticationProvider` y la carga dinámica del agente de Mockito. No impidieron las ejecuciones, pero no se consideran resueltas.
- Definir retención y una copia externa protegida: los respaldos actuales permanecen en el mismo equipo y el script no elimina los antiguos.
- No se realizaron pruebas de carga, auditoría completa de seguridad ni análisis de vulnerabilidades de dependencias.

Las pruebas y verificaciones descritas no sustituyen las constancias de talleres ni las observaciones del docente.

## 6. Evidencias de la entrega

Los resultados originales están reunidos en [un archivo de evidencias](evidencias/pruebas-2026-12-07/resultados-pruebas.txt). Las capturas se identificaron durante la sesión con estos códigos; al consolidar este documento todavía no estaban incorporadas en esa carpeta:

| Códigos | Contenido |
|---|---|
| PU-01 a PU-05, PI-01 a PI-06 y PA-01 | Ejecuciones individuales y conjunto de 111 pruebas. |
| DEP-01, DEP-01B y DEP-02 | Empaquetado, existencia y arranque del JAR. |
| PF-01 y PF-02 | Consulta del reporte y apertura del Excel. |
| MON-01 a MON-04 | Salud, memoria, solicitudes HTTP y logs JSON. |
| SEG-01 y SEG-02 | Redirección sin sesión y rechazo al rol OPERATIVO. |
| MANT-01 a MANT-07 | Respaldo, restauración, permisos, script y cron. |

Publicar código, documentación y evidencias revisadas. Mantener fuera de Git los respaldos SQL, el perfil de credenciales y los logs operativos completos.
