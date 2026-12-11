# MermaCero · Backend

API REST de **MermaCero**, una aplicación web de código abierto para controlar el inventario, las recetas, las ventas y las mermas de un restaurante. El backend está hecho con Spring Boot, persiste en PostgreSQL y lo consume un frontend en Angular que vive en otro repositorio.

## Qué hace

- **Seguridad y usuarios:** inicio de sesión con JWT y tres roles (`ADMINISTRADOR`, `COCINERO` y `CAJERO`). El administrador gestiona los usuarios.
- **Carta y recetas:** platos con su receta, costo estimado y margen de ganancia.
- **Inventario y compras:** catálogo de insumos, alertas de stock mínimo, proveedores y compras que crean lotes con fecha de vencimiento.
- **Ventas:** registro de ventas que descuenta los insumos de los lotes que vencen primero (FEFO) y anulación de ventas del día, que devuelve el stock a sus lotes.
- **Mermas y vencimientos:** lotes por vencer, registro de mermas por lote y reporte de mermas por insumo y motivo.

## Tecnologías

- Java y Maven (con Maven Wrapper)
- Spring Boot 4.1.3: Web, Data JPA, Validation y HATEOAS
- Spring Security con JWT (JJWT 0.12.6) y contraseñas con BCrypt
- PostgreSQL (driver `org.postgresql:postgresql`)
- springdoc-openapi 3.2.1 (Swagger UI)
- Pruebas: JUnit 5, Mockito, AssertJ, MockMvc y H2 en memoria para las pruebas de repositorio
- Calidad: JaCoCo y SonarQube

## Requisitos

- **JDK 21.** El código se compila con nivel de lenguaje 17.
- **PostgreSQL 16 o superior**, en `localhost:5432`.
- No hace falta instalar Maven: el proyecto incluye `mvnw` (Linux y macOS) y `mvnw.cmd` (Windows).

## Estructura del repositorio

```
.
├── LICENSE
├── README.md
└── MermaCero/            proyecto Maven (pom.xml, mvnw, src/)
```

Todos los comandos de Maven se ejecutan dentro de la carpeta `MermaCero/`.

## Base de datos

El esquema lo crean **scripts SQL**; Hibernate solo lo valida (`ddl-auto=validate`), así que la aplicación no arranca si las tablas no existen o no coinciden con las entidades.

Los scripts están en una carpeta `db/` que **no forma parte de este repositorio y se entrega aparte**. Colócala en la raíz del repositorio y ejecuta, en este orden:

```bash
psql -U postgres -f db/00_crear_base.sql
psql -U postgres -d mermacero -f db/01_esquema.sql
psql -U postgres -d mermacero -f db/02_datos_iniciales.sql
```

- `00_crear_base.sql` crea la base `mermacero`.
- `01_esquema.sql` crea las tablas. Se puede volver a ejecutar para reiniciar la base: elimina las tablas y las crea de nuevo.
- `02_datos_iniciales.sql` carga los roles y datos de ejemplo de un restaurante de comida criolla (proveedores, insumos, platos y recetas).

Si prefieres, puedes ejecutar los mismos scripts desde pgAdmin.

## Variables de entorno

| Variable | Obligatoria | Descripción |
|---|---|---|
| `DB_PASSWORD` | Sí | Contraseña del usuario `postgres` de la base de datos. |
| `JWT_SECRET` | Sí | Clave para firmar los tokens JWT, en **Base64 estándar** y de al menos 256 bits (32 bytes). |
| `ADMIN_PASSWORD` | No | Contraseña del administrador inicial. Si no se define, se usa `admin123`. |

Para generar un `JWT_SECRET` válido:

```bash
openssl rand -base64 48
```

Ejemplo de configuración en PowerShell:

```powershell
$env:DB_PASSWORD = "tu-contraseña"
$env:JWT_SECRET = "valor-generado-con-openssl"
```

En Linux o macOS:

```bash
export DB_PASSWORD="tu-contraseña"
export JWT_SECRET="valor-generado-con-openssl"
```

Ninguno de estos valores está en el repositorio. Si trabajas desde IntelliJ IDEA, puedes definirlos en la configuración de ejecución de la aplicación.

## Cómo ejecutar

Desde la carpeta `MermaCero/`:

```bash
./mvnw spring-boot:run
```

En Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

La API queda disponible en `http://localhost:8080`.

## Documentación de la API (Swagger)

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- Definición OpenAPI: <http://localhost:8080/v3/api-docs>

Para probar los endpoints protegidos: ejecuta `POST /api/auth/login`, copia el `token` de la respuesta y pulsa **Authorize** en Swagger UI para pegarlo.

## Usuario administrador inicial

Al arrancar, si la tabla `usuario` está vacía, la aplicación crea un administrador:

| Campo | Valor |
|---|---|
| Email | `admin@mermacero.pe` |
| Contraseña | el valor de `ADMIN_PASSWORD`, o `admin123` si no se definió |

Cambia esa contraseña fuera de un entorno de desarrollo. Desde ese usuario puedes crear los demás con `POST /api/usuarios`.

## Permisos por rol

| Ruta | Acceso |
|---|---|
| `/api/auth/**` y Swagger | Público |
| `/api/usuarios/**` | `ADMINISTRADOR` |
| `GET /api/platos/**` | Cualquier usuario autenticado |
| Escritura en `/api/platos/**` | `ADMINISTRADOR` |
| `GET /api/insumos/**`, `GET /api/lotes/**` | `ADMINISTRADOR`, `COCINERO` |
| Resto de `/api/insumos/**`, `/api/proveedores/**`, `/api/compras/**` | `ADMINISTRADOR` |
| `/api/ventas/**` | `ADMINISTRADOR`, `CAJERO` |
| `/api/mermas/**` | `ADMINISTRADOR`, `COCINERO` |
| `/api/reportes/**` | `ADMINISTRADOR` |

Las respuestas de error, incluidas las de 401 y 403, siguen un único formato JSON: `fechaHora`, `estado`, `error` y `mensaje`.

## Pruebas y calidad

Desde la carpeta `MermaCero/`:

```bash
./mvnw clean test      # ejecuta las pruebas
./mvnw clean verify    # además verifica la cobertura mínima de 95 % con JaCoCo
```

El reporte de cobertura se genera en `MermaCero/target/site/jacoco/index.html`. Las pruebas no necesitan PostgreSQL: las de repositorio usan H2 en memoria.

### Resultados

| Indicador | Resultado |
|---|---|
| Pruebas automatizadas | 339, todas en verde |
| Cobertura de instrucciones (JaCoCo) | 97 % |
| SonarQube | Quality Gate: Passed |

La cobertura excluye únicamente la clase principal con el método `main`.

### Análisis con SonarQube (opcional)

Con SonarQube corriendo en `http://localhost:9000` y un token guardado en la variable de entorno `SONAR_TOKEN`:

```powershell
./mvnw clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar "-Dsonar.token=$env:SONAR_TOKEN"
```

## Licencia

Distribuido bajo la licencia [Apache 2.0](LICENSE).
