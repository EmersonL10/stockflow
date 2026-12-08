
# StockFlow

Sistema web para la gestión operativa y administrativa de Honoria Express S.A.C., desarrollado para centralizar el control de conductores, vehículos, turnos, salidas, encomiendas y movimientos de caja.

## Tecnologías

- Java 21 y Spring Boot
- Spring MVC y Spring Data JPA
- Hibernate y MySQL
- Thymeleaf, HTML, CSS y JavaScript
- Maven, Git y GitHub

## Funcionalidades

- **Conductores:** registro, actualización, consulta e inactivación.
- **Vehículos:** gestión de unidades, propietarios e historial.
- **Turnos:** registro y organización de llegadas.
- **Salidas:** control de viajes, pasajeros y cuota de agencia.
- **Encomiendas:** recepción, asignación, despacho y entrega.
- **Caja:** apertura, cobros, movimientos y cierre con arqueo.
- **Reportes:** consultas por fechas y exportación a Excel.
- **Seguridad:** autenticación y autorización mediante roles.

## Arquitectura

El sistema aplica MVC, DAO y principios SOLID mediante la separación de controladores, servicios, repositorios y vistas.

Documentación técnica:

- [Diseño técnico: alcance, arquitectura y librerías](docs/diseno-tecnico.md)
- [Pruebas, despliegue, monitoreo y mantenimiento](docs/entrega-final.md)

## Ejecución local

**Requisitos:** Java 21, MySQL y Maven.

1. Disponer de la base de datos `stockflow_db` en MySQL.
2. Configurar las variables de entorno `DB_PASSWORD` y `APP_ADMIN_PASSWORD`.
3. Ejecutar la aplicación:

```powershell
.\mvnw.cmd spring-boot:run
```

4. Abrir `http://localhost:8080`.

## Pruebas

Las pruebas unitarias y de integración de los módulos se conservan en `src/test`. Las integraciones utilizan una base independiente llamada `stockflow_test`, configurada con `create-drop`; esa base debe prepararse antes de ejecutar la suite. No utilizar la base principal con ese perfil.

Con la base de pruebas preparada:

```powershell
.\mvnw.cmd test
```

## Informe académico

[Informe final del proyecto](docs/entregables/StockFlow_Informe_Final.docx).

[Informe anterior del avance 3](docs/entregables/StockFlow_Informe_Avance_3.docx).

[Evidencias de pruebas, despliegue, monitoreo y respaldos](docs/evidencias/StockFlow_Evidencias_Entrega_Final.docx).
