# Diseño técnico de StockFlow

Este documento reúne el alcance, la arquitectura y el uso de librerías. Los resultados actuales de pruebas y operación se encuentran en [la entrega final](entrega-final.md). Las verificaciones de octubre se conservan como antecedentes y no se presentan como nuevas ejecuciones.

## Alcance y trazabilidad de StockFlow

Alcance delimitado para esta entrega a partir de las funciones implementadas. No se presenta como aprobación previa del docente. Las pruebas y revisiones permiten demostrar requisitos concretos; no se declara un porcentaje de cobertura del curso sin aceptación de esta delimitación.

| ID | Módulo | Requisito | Clase | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- |
| RF01 | Acceso | Autenticación y permisos según rol | SecurityConfig.java | seguridadYCsrF | Implementado |
| RF02 | Conductores | Registrar, editar, consultar e inactivar | ConductorController.java | verificar-registros.cjs (registro, edición, duplicado e inactivación) | Implementado y verificado con ocho casos QA de registros |
| RF03 | Vehículos | Registrar, editar, consultar e inactivar | VehiculoController.java | verificar-registros.cjs (registro, edición, duplicado e inactivación) | Implementado y verificado con ocho casos QA de registros |
| RF04 | Turnos | Llegadas y cola exclusiva del día en Lima | TurnoServiceImpl.java | colaDiariaNoMezclaPendientesAntiguosNiReescribeSuFecha | Implementado |
| RF05 | Salidas | Registrar viaje, ruta libre y validar capacidad | SalidaServiceImpl.java | rechazaExcesoDeCapacidad | Implementado |
| RF06 | Salidas | Permitir elegir un vehículo sin imponer el primero | SalidaServiceImpl.java | permiteElegirVehiculoAunqueNoSeaElPrimero | Implementado |
| RF07 | Cuotas | Generar S/ 10 y cobrar al salir o después | SalidaServiceImpl.java | permitePagarAlRegreso | Implementado |
| RF08 | Historial | Consultar hoy, por fecha y todos los viajes | SalidaController.java | viajesDeHoyPorFechaYTodosNoOcultanElHistorial | Implementado |
| RF09 | Encomiendas | Registrar paquete, remitente y destinatario | EncomiendaServiceImpl.java | formularioHttpProtegeEstadosImportesDeCobroYDatosDeAuditoria | Implementado |
| RF10 | Transporte | Asignar vehículo y conductor antes de salir | EncomiendaServiceImpl.java | asignacionValidaRutaFechaYPermiteRetirarAntesDeSalir | Implementado |
| RF11 | Carga | Confirmar manifiesto y despachar en una transacción | SalidaServiceImpl.java | salidaExigeCargaConfirmadaYDespachaTodosLosPaquetesAtomicamente | Implementado |
| RF12 | Entrega | Confirmar llegada y entregar a destinatario pagado | EncomiendaServiceImpl.java | entregaRequiereDestinoPagoYDocumentoCorrecto | Implementado |
| RF13 | Caja | Apertura, movimientos y cobros vinculados | CajaServiceImpl.java | aperturaMovimientosDigitalesYArqueoConDiferencia | Implementado |
| RF14 | Arqueo | Comparar efectivo, conservar conteo y cerrar | CajaController.java | cierreFallidoConservaConteoYPermiteCorregirMotivo | Implementado |
| RF15 | Corte diario | Bloquear caja anterior y cerrar antes de abrir hoy | CajaSesion.java | corteDiarioMuestraArqueoPendienteYPermiteCerrarAyerYAbrirHoy | Implementado |
| RF16 | Excel | Exportar selección y resumen por ruta | ExportacionSalidasService.java | excelHttpRespetaFiltrosPermisosYDatosNumericos | Implementado |
| RF17 | Inicio | Mostrar indicadores persistidos de la operación | InicioService.java | inicioMuestraDatosRealesSinIndicadoresDeEjemplo | Implementado |
| RF18 | Concurrencia | Impedir pagos duplicados y operaciones parciales | CajaServiceImpl.java | cierreConcurrenteConPagoNoPierdeNiDesvinculaDinero | Implementado |

### Fuera de este alcance

Venta individual de pasajes, mantenimiento de vehículos, sanciones, facturación fiscal, conciliación automática con bancos/billeteras, devoluciones y despliegue productivo. La gestión de cuentas por una interfaz administrativa tampoco se declara implementada. No se atribuyen funciones al sistema por la mera existencia de tablas antiguas.

### Ampliación verificada el 26/10/2026

- Reportes por rango inclusivo y módulo: Salidas, Encomiendas y Caja, con Excel y permisos. `ReporteService` y `ReportesIntegrationTests`.
- Inicio: vehículos activos e ingresos recibidos hoy; el importe financiero se entrega solo a Administrador y Caja.
- Vehículos: propietario opcional e historial paginado de conductores por los turnos registrados.
- Registros activos: validación transaccional de nuevas llegadas, partidas y asignaciones. `RegistrosActivosIntegrationTests`.

Antecedente de esa ampliación: 109 pruebas aprobadas, 28 comprobaciones responsive y tres descargas Excel. Las rutas de evidencia antiguas no se conservan en esta copia, por lo que no se presentan como adjuntos actuales.

## Arquitectura de StockFlow

StockFlow usa Java 21, Spring Boot, MVC, Thymeleaf y MySQL. La base operativa configurada es `stockflow_db`. El perfil de integración apunta a una base independiente `stockflow_test`, que debe prepararse antes de ejecutar esas pruebas.

### MVC y separación en capas

- Vista: `resources/templates`, `static/css` y `static/js`. Recibe datos del controlador y presenta formularios, listados y resultados. No decide el importe de las cuotas.
- Controlador: `controller`. Recibe solicitudes, controla errores de formulario y selecciona vistas o respuestas de descarga.
- Modelo: entidades, servicios y repositorios. Representa datos, aplica reglas y persiste las operaciones.

Ejemplo: `salidas/formulario.html` → `SalidaController.guardar` → `SalidaServiceImpl.guardar` → `SalidaRepository.saveAndFlush` → MySQL → redirección → consulta y renderizado del listado.

### DAO mediante repositorios

`SalidaRepository` y los demás repositorios encapsulan el acceso a los datos mediante Spring Data JPA. Cumplen la responsabilidad de DAO sin duplicar una clase DAO adicional. Hibernate traduce las operaciones al motor MySQL. `buscarParaCobro` incorpora un bloqueo pesimista dentro de una transacción para proteger cobros y ediciones concurrentes.

### Principios SOLID demostrables

- Responsabilidad única: `ConsultaSalidasService` selecciona registros, `ExportacionSalidasService` construye el Excel y `SalidaServiceImpl` administra reglas operativas y transacciones.
- Inversión de dependencias: los controladores dependen de contratos `SalidaService` y `TurnoService`, que se inyectan por constructor. Los repositorios son interfaces. Las pruebas sustituyen esas dependencias por mocks.

Estas son evidencias específicas; no se afirma cumplimiento automático de todos los principios SOLID. La existencia de pruebas tampoco acredita por sí sola un proceso TDD histórico.

### Presentación compartida

`ReporteController` y `ReporteService` consultan Salidas, Encomiendas y Caja por fechas y generan XLSX. Inicio muestra vehículos activos e ingresos del día con permisos financieros. Vehículos conserva propietario y consulta la relación histórica con conductores mediante Turno. Ver [alcance y trazabilidad](#alcance-y-trazabilidad-de-stockflow).

`InicioService` consulta indicadores agregados para el inicio; `HomeController` los entrega a la vista. La navegación se comparte mediante el fragmento de sidebar. La presentación adapta tablas y formularios sin cambiar las reglas de cobro.

### Seguridad

`ValidacionTransporteService` comprueba conductor y vehículo persistidos antes de guardar una llegada, iniciar un viaje o asignar un paquete. La comprobación comparte la transacción y mantiene bloqueos de lectura sobre los registros maestros. Los cobros y la finalización de viajes anteriores conservan su historial.

Spring Security autentica y aplica roles. BCrypt se usa para contraseñas; los formularios conservan CSRF. `@InitBinder` limita campos aceptados; el servidor decide cuota, estado y usuario del cobro. La descarga requiere Administrador, Operativo o Caja y responde `Cache-Control: no-store`. Los textos exportados se escriben como celdas STRING, nunca como fórmulas. Los eventos propios descritos registran datos operativos mínimos; no deben incluir contraseñas, DNI ni contenido libre de formularios.

### Límites actuales

Caja usa formularios DTO separados de las entidades. `CajaServiceImpl` controla apertura, movimientos y cierre; `CajaSesionRepository` bloquea la sesión antes de modificarla. Los cobros de `SalidaServiceImpl` y su movimiento de Caja se confirman o revierten juntos.

Encomiendas usa DTOs en `dto`, controlador, servicio y repositorios propios. El envío tiene estados separados del pago, eventos de seguimiento y consultas paginadas en base de datos. Su cobro se confirma junto con el movimiento de Caja; el despacho se coordina con Salida mediante bloqueo. Ver [alcance](#alcance-y-trazabilidad-de-stockflow).

La consulta de Salidas todavía carga el historial antes de filtrar en memoria. El Excel limita la selección a 10000 filas antes de construir el libro, pero eso no limita la consulta inicial. Para volúmenes mayores se requiere filtrado y paginación en la base. El desarrollo usa `ddl-auto=update`; no sustituye migraciones versionadas.

## Aplicación de cuatro librerías Java

### Apache POI

`ExportacionSalidasService` usa `XSSFWorkbook` para generar tres hojas: Salidas, Resumen por ruta y Lectura del reporte. Incluye encabezados, filas numéricas para importes, filtros y encabezado inmovilizado. El botón Exportar a Excel del listado solicita GET `/salidas/exportar` con los mismos campos del formulario de consulta.

No exporta la recaudación del transportista como ingreso de agencia. Los históricos sin cuota mantienen su importe vacío. Las cuotas anuladas no se suman en pagadas o pendientes. El resumen agrupa las cuotas de las salidas seleccionadas, no equivale al dinero cobrado durante un día ni a un cierre de Caja.

### Google Guava

`ConsultaSalidasService.agruparPorRuta` construye un `ImmutableListMultimap<String, Salida>`. Permite agrupar varias salidas bajo una ruta para construir la segunda hoja del Excel. La estructura del agrupamiento es inmutable; las entidades contenidas no se vuelven inmutables por este hecho.

### Apache Commons Lang

`ConsultaSalidasService.normalizar` utiliza `StringUtils.defaultString` y `normalizeSpace` para aceptar filtros vacíos o nulos y normalizar espacios. La comparación de placa ignora mayúsculas; la comparación de ruta normaliza los espacios de ambos lados. Se usa la misma selección para el listado y el Excel, sin reescribir los registros históricos. No se presenta esta normalización como una defensa contra SQL injection: el acceso a datos sigue usando JPA.

### Logback

El proveedor incluido por Spring Boot procesa las llamadas SLF4J. El controlador registra conflictos de integridad y el exportador registra únicamente cantidad de filas y rutas al terminar de construir el archivo. El registro se guarda en `logs/stockflow.log` o la ruta definida con `STOCKFLOW_LOG_FILE`.

La configuración rota por día y tamaño de 10 MB, conserva hasta 14 días y aplica un límite de archivo histórico de 100 MB. `logs/` está excluido de Git. El evento de exportación acredita generación del archivo en el servidor, no recepción efectiva por el usuario. No sustituye una auditoría financiera.

### Verificación

`ReporteSalidasTests` abre los bytes reales del Excel con POI y verifica tipos, resumen, históricos, cuotas anuladas, selección de filtros y límite de filas. `SalidasIntegrationTests.excelHttpRespetaFiltrosPermisosYDatosNumericos` verifica descarga, permisos, encabezados y contenido real usando MySQL aislado.

```powershell
.\mvnw.cmd test
.\mvnw.cmd dependency:tree "-Dincludes=org.apache.poi:*,com.google.guava:*,org.apache.commons:commons-lang3,ch.qos.logback:*"
```

El perfil test recrea tablas únicamente en `stockflow_test`. No dirigirlo a una base operativa. Las versiones están declaradas en el POM y Logback está administrado por Spring Boot.

Verificación del 24/10/2026: 37 pruebas aprobadas, sin fallos, errores ni omisiones. Descarga autenticada en Chromium sobre localhost:18080 y base de QA, con cinco anchos de pantalla sin desbordamiento. Evidencias locales en `target/evidencias-librerias`; `scripts/verificar-exportacion.cjs` permite repetir la comprobación contra la instancia aislada. El archivo descargado contiene datos de QA, no datos de producción.

Referencias: [Apache POI](https://poi.apache.org/components/spreadsheet/quick-guide.html), [Guava](https://github.com/google/guava/releases), [Commons Lang](https://commons.apache.org/proper/commons-lang/apidocs/org/apache/commons/lang3/StringUtils.html), [Logback](https://logback.qos.ch/manual/).

La validación posterior del 25/10/2026 amplió la suite general a 77 pruebas aprobadas. La cifra de 37 corresponde a la verificación histórica de la incorporación del reporte. El informe del avance 3 se conserva en entregables; los resultados actuales están documentados en entrega-final.md.
