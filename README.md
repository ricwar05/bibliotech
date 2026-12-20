<p align="center"><img src="docs/logo.png" alt="Logo de BiblioTech" width="120"></p>

# BiblioTech Panamá

Aplicación de escritorio para administrar una biblioteca: catálogo de libros, socios, préstamos, devoluciones con multa y reportes exportables a CSV (se abre en Excel) y PDF. Los datos se guardan en Supabase (PostgreSQL en la nube).

📖 **Documentación completa en la [Wiki](https://github.com/ricwar05/bibliotech/wiki)**: arquitectura, diagramas UML, modelo de datos, manual de configuración, manual de usuario y plan de pruebas.

![Pantalla de inicio](docs/capturas/v2-home.png)

## Funcionalidades

- Inicio de sesión con contraseñas cifradas con BCrypt.
- **Usuarios y roles configurables:** el administrador crea usuarios, crea roles nuevos (por ejemplo, "Asistente") y elige a qué módulos tiene acceso cada rol (libros, socios, préstamos, reportes, usuarios). El menú solo muestra lo que el rol permite.
- Pantalla de inicio con resumen: títulos, ejemplares disponibles, préstamos activos y vencidos, y los préstamos que requieren atención.
- Registro, edición, eliminación y búsqueda de libros y socios, con validaciones.
- Préstamos y devoluciones con cálculo automático de multa (B/. 0.50 por día de atraso, máximo B/. 10.00).
- Búsqueda instantánea mientras se escribe.
- Reportes (libros más prestados, préstamos vencidos y socios con multas) con exportación a CSV y PDF.
- Aviso y reconexión automática si se cae la conexión a internet.
- Interfaz con menú lateral fijo y tema propio en verde oliva y café chocolate (`ui/bibliotech.css`). La ventana conserva su tamaño o maximizado al cambiar de pantalla.
- Logo propio inspirado en el pórtico de la Escuela Normal Juan Demóstenes Arosemena de Santiago de Veraguas (`docs/logo.svg`).
- Préstamos y devoluciones seguros aunque dos bibliotecarios trabajen a la vez: el inventario se actualiza de forma atómica en la base de datos.

## Tecnologías

| Tecnología                | Versión        |
| ------------------------- | -------------- |
| Java (JDK)                | 21             |
| JavaFX                    | 21.0.5         |
| Maven                     | 3.9 o superior |
| Supabase (PostgreSQL)     | —              |
| Driver JDBC de PostgreSQL | 42.7.4         |
| jBCrypt                   | 0.4            |
| OpenPDF                   | 1.4.4          |
| JUnit 5                   | 5.11.3         |

## Instalación rápida

1. Clonar el repositorio:
   ```
   git clone https://github.com/ricwar05/bibliotech.git
   cd bibliotech
   ```
2. En el SQL Editor de Supabase, ejecutar en orden `database/01_schema.sql`, `database/02_seed.sql` y `database/03_roles_y_permisos.sql`.
   Si la base ya existía con las versiones anteriores, basta con ejecutar `03_roles_y_permisos.sql` una sola vez: convierte a los usuarios ADMIN en Administrador y a los LIBRARIAN en Bibliotecario.
3. Copiar `application.properties.example` como `application.properties` en la raíz del proyecto (junto a `pom.xml`) y completar `db.url`, `db.user` y `db.password` con los datos de Supabase → Connect → Session pooler. Este archivo **no se sube** al repositorio.
4. Probar y ejecutar:
   ```
   mvn clean test
   mvn clean javafx:run
   ```

Los pasos detallados, la región de Supabase y los errores conocidos están en el [Manual de configuración](https://github.com/ricwar05/bibliotech/wiki/Manual-de-configuración).

## Estructura del código (paquete `pa.bibliotech`)

| Paquete           | Responsabilidad                                   |
| ----------------- | ------------------------------------------------- |
| `ui`              | Controladores de las pantallas JavaFX             |
| `service`         | Reglas del negocio y validaciones                 |
| `repository`      | Interfaces de acceso a datos                      |
| `repository.jdbc` | Implementaciones con JDBC y `PreparedStatement`   |
| `domain`          | Entidades y records de reportes                   |
| `strategy`        | Cálculo de multas (patrón Strategy)               |
| `report`          | Exportación de reportes (patrón Factory Method)   |
| `exception`       | Excepciones propias                               |
| `config`          | Configuración y conexión única (patrón Singleton) |

## Calidad

- 54 pruebas automáticas con JUnit 5 (`mvn clean test`), que también corren en GitHub Actions en cada push y Pull Request.
- Plan de pruebas manual con 22 casos: ver la página [Plan de pruebas](https://github.com/ricwar05/bibliotech/wiki/Plan-de-pruebas).
- Flujo de trabajo con Jira (una rama por historia) y Pull Requests revisados por otro integrante antes de integrarse a `develop`.

## Equipo

| Integrante     | Rol                |
| -------------- | ------------------ |
| Ricardo Guerra | Líder del proyecto |
| Nelson Guerra  | Desarrollador      |
| Pedro Martínez | Desarrollador      |
