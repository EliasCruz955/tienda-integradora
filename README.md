# Proyecto integrador individual — Tienda en línea

**Autor:** Elias Emmanuel Cruz Santana  
**Dominio:** catálogo de productos, categorías y descuentos.  
**Modalidad:** aplicación distribuida mediante servicios HTTP.

## 1. Objetivo

Desarrollar una tienda en línea que permita consultar y registrar productos desde Telegram. El sistema utiliza una API REST en Spring Boot para administrar los datos en MySQL y un servicio auxiliar en Node.js para calcular descuentos por categoría. El bot se ejecuta localmente y consume exclusivamente la API principal publicada en Railway.

## 2. Arquitectura y funcionamiento

```mermaid
flowchart TD
    U[Usuario en Telegram] <-->|Mensajes| B[Bot Java - Local]
    B <-->|HTTPS y JSON| S[Spring Boot - Railway]
    S <-->|JPA / JDBC| M[(MySQL - Railway)]
    S <-->|HTTP sobre HTTPS público| N[Node.js / Express - Railway]
```

1. El usuario escribe un comando en Telegram.
2. El bot Java interpreta el mensaje y envía una petición HTTP al servicio principal.
3. Spring Boot valida la solicitud y consulta o guarda los datos en MySQL.
4. Para construir las respuestas de productos, Spring consulta el servicio auxiliar enviando el precio y la categoría.
5. Node.js calcula el porcentaje de descuento y el precio final y los devuelve en JSON.
6. Spring integra los datos del producto y el descuento en su respuesta.
7. El bot interpreta el JSON y muestra el resultado en Telegram.

El bot no se conecta directamente a MySQL ni a Node.js. El auxiliar no utiliza base de datos. Si el auxiliar falla, el principal debe devolver los datos del producto sin los campos del descuento.

## 3. Tecnologías utilizadas

| Tecnología | Función |
|---|---|
| Java 21 | Desarrollo del servicio principal y ejecución del bot en IntelliJ IDEA |
| Spring Boot 4.1.1 | API REST y configuración de la aplicación |
| Spring Data JPA / Hibernate | Persistencia y relación entre entidades |
| MySQL / JDBC | Almacenamiento de productos y categorías |
| Spring Security | Autenticación HTTP Basic |
| Jakarta Validation | Validación de las solicitudes |
| Node.js / Express | API auxiliar de descuentos |
| TelegramBots 6.9.0 | Conexión del bot con Telegram |
| org.json 20240303 | Lectura y construcción de JSON en Java |
| Maven / npm | Administración de dependencias |
| Railway | Despliegue de los dos servicios y alojamiento de MySQL |
| Postman | Pruebas de endpoints y códigos HTTP |
| Git / GitHub | Control de versiones y repositorio de entrega |

El bot base tiene como objetivo de compilación Java 17; puede abrirse con JDK 21.

## 4. Servicios y datos de entrega

| Componente | Dirección / ubicación |
|---|---|
| Servicio principal (`clever-growth`) | https://clever-growth-production-893e0d32.up.railway.app |
| Servicio auxiliar (`meticulous-solace`) | https://meticulous-solace-production-676951a4.up.railway.app |
| Base de datos | MySQL en el proyecto `noble-harmony` de Railway |
| Bot de Telegram | Local, ejecutando `bot.Main` |
| Username del bot | **@REEMPLAZAR_CON_USERNAME_REAL** |

Las URLs corresponden a los dominios mostrados durante el despliegue. Verificar que continúen activos antes de la revisión.

## 5. Estructura del repositorio

```text
IntegradoraTienda/
├── servicio-principal/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/productos/
│       │   ├── config/
│       │   ├── controller/
│       │   ├── dto/
│       │   ├── exception/
│       │   ├── model/
│       │   ├── repository/
│       │   ├── service/
│       │   └── ProductosApplication.java
│       └── resources/application.properties
├── servicio-auxiliar/
│   ├── app.js
│   ├── package.json
│   └── package-lock.json
├── bot-telegram/
│   ├── pom.xml
│   └── src/main/java/bot/
│       ├── Main.java
│       ├── ConexionBot.java
│       ├── ClienteApi.java
│       ├── LogicaBot.java
│       └── ModoConsola.java
├── .gitignore
└── README.md
```

`token.txt` y `credenciales.txt` se crean localmente junto al `pom.xml` del bot; no forman parte del repositorio.

## 6. Servicio principal: Spring Boot y MySQL

### Modelo de datos

La entidad `Category` representa una categoría y la entidad `Product` representa un producto. Existe una relación **uno a muchos (1:N)**: una categoría puede tener varios productos y cada producto pertenece a una categoría.

```mermaid
erDiagram
    CATEGORY ||--o{ PRODUCT : contiene
    CATEGORY {
        long id PK
        string name
        boolean active
    }
    PRODUCT {
        long id PK
        string name
        double price
        int stock
        long category_id FK
    }
```

En `Product.java` se utiliza `@ManyToOne` y `@JoinColumn(name = "category_id")`. En `Category.java`, `@OneToMany(mappedBy = "category")` representa el lado inverso. Hibernate administra las tablas y su relación mediante las entidades. Los datos permanecen en MySQL aunque se reinicie la API.

### Capas principales

| Archivo o paquete | Responsabilidad |
|---|---|
| `model/Category.java`, `model/Product.java` | Entidades y relación de base de datos |
| `CategoryRepository`, `ProductRepository` | Consultas y operaciones de persistencia |
| `CategoryService`, `ProductService` | Reglas de negocio, búsqueda, validación y registro |
| `CategoryController`, `ProductController` | Endpoints HTTP y códigos de respuesta |
| `ProductRequest`, `CategoryRequest` | Datos de entrada y validaciones |
| `ProductResponse`, `CategoryResponse` | Datos que se devuelven al cliente |
| `DiscountResponse` | Representación de la respuesta de Node.js |
| `DiscountService`, `HttpConfig` | Comunicación HTTP con el auxiliar y tiempos de espera |
| `SecurityConfig` | GET públicos y escrituras autenticadas |
| `GlobalExceptionHandler` y excepciones | Manejo de errores de la API |
| `ProductosApplication` | Punto de entrada de Spring Boot |

### Endpoints del catálogo

| Método | Ruta | Autenticación | Respuesta esperada |
|---|---|---|---|
| GET | `/products` | No | 200, lista de productos |
| GET | `/products/{id}` | No | 200 o 404 |
| GET | `/categories` | No | 200, lista de categorías |
| GET | `/categories/{id}` | No | 200 o 404 |
| GET | `/categories/{id}/products` | No | 200 o 404 si la categoría no existe |
| POST | `/products` | Basic Auth | 201, 400, 401 o 404 según el caso |
| POST | `/categories` | Basic Auth | 201 si la creación es válida |

Una categoría existente sin productos devuelve una lista vacía. Para un producto, el nombre no debe estar vacío, el precio debe ser positivo, el stock debe ser cero o mayor y se requiere un ID de categoría existente.

Ejemplo de creación de categoría (`POST /categories`):

```json
{
  "name": "Electronica",
  "active": true
}
```

Ejemplo de creación de producto (`POST /products`):

```json
{
  "name": "Laptop",
  "price": 10000,
  "stock": 5,
  "categoryId": 1
}
```

Ejemplo de respuesta del catálogo con descuento, como se observó en la prueba del servicio desplegado:

```json
{
  "id": 1,
  "name": "Laptop",
  "price": 10000.0,
  "stock": 5,
  "categoryId": 1,
  "categoryName": "Electronica",
  "porcentajeDescuento": 12,
  "precioFinal": 8800.0
}
```

Los IDs dependen de los registros existentes en la base de datos.

### Configuración de `application.properties`

```properties
spring.application.name=productos

# Conexion MySQL
spring.datasource.url=jdbc:mysql://${DB_HOST}:${DB_PORT}/${DB_NAME}
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASS}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# Basic Auth
spring.security.user.name=${API_USER}
spring.security.user.password=${API_PASS}

# Servicio auxiliar
aux.url=${AUX_URL:http://localhost:3001}

# Puerto
server.port=${PORT:8080}
```

Las variables de entorno permiten separar las credenciales de la configuración del código. `ddl-auto=update` permite crear y actualizar las tablas durante el arranque sin borrar los registros existentes de forma intencionada.

### Basic Auth

Los GET son públicos y las escrituras requieren un usuario y una contraseña definidos mediante `API_USER` y `API_PASS`. No se utiliza JWT, tabla de usuarios ni autorización basada en roles. El encabezado `Authorization: Basic ...` contiene las credenciales codificadas en Base64, por lo que las peticiones públicas autenticadas utilizan HTTPS.

**Credenciales de prueba para la revisión**

- Usuario: `REEMPLAZAR_CON_USUARIO_DE_PRUEBA`
- Contraseña: entregar de forma privada al profesor; debe coincidir con `API_PASS`.

Si el profesor exige que ambas aparezcan en el README, utilizar un repositorio privado con acceso concedido al profesor y una cuenta exclusiva de demostración. No publicar una contraseña que permita modificar datos en una API pública.

## 7. Servicio auxiliar: Node.js

El archivo `app.js` define la lógica de descuentos utilizando Express. No almacena productos ni categorías en una base de datos: recibe únicamente los valores necesarios, calcula el descuento y devuelve un JSON.

| Método | Ruta | Función |
|---|---|---|
| GET | `/` | Comprobar el estado del servicio |
| GET | `/api/descuento?precio=1000&categoria=Electronica` | Calcular el descuento y el precio final |

### Porcentajes por categoría

| Categoría | Descuento |
|---|---:|
| Electronica | 12% |
| Ropa | 18% |
| Deportes | 15% |
| Hogar | 8% |
| Accesorios | 5% |
| Otras categorías | 0% |

**Fórmula:** `precioFinal = precio * (1 - porcentaje / 100)`; el resultado se redondea a dos decimales.

Ejemplo de la prueba realizada en Postman:

```json
{
  "precio": 1000,
  "categoria": "Electronica",
  "porcentaje": 12,
  "precioFinal": 880
}
```

Prueba pública: [calcular descuento](https://meticulous-solace-production-676951a4.up.railway.app/api/descuento?precio=1000&categoria=Electronica).

El servicio valida los datos de entrada y utiliza `process.env.PORT || 3001`. Para ejecutarlo localmente:

```bash
cd servicio-auxiliar
npm install
npm start
```

### Comunicación entre Spring y Node.js

`DiscountService` construye una petición GET hacia la URL configurada en `AUX_URL`, agrega `/api/descuento` y los parámetros `precio` y `categoria`. Spring interpreta el JSON y `ProductService` integra `porcentajeDescuento` y `precioFinal` en `ProductResponse`.

La estrategia implementada en la guía utiliza `RestTemplate`, límites de conexión y lectura y captura de excepciones HTTP. Si el servicio auxiliar no está disponible, se devuelve `null` como resultado del descuento y se omiten los campos correspondientes mediante `@JsonInclude(NON_NULL)`. Se debe comprobar este comportamiento con una prueba de caída del auxiliar antes de la entrega.

## 8. Despliegue en Railway

Se creó el proyecto `noble-harmony` con tres componentes: una base MySQL, el servicio principal y el servicio auxiliar. Los servicios se conectaron al repositorio propio de GitHub, seleccionando la carpeta correspondiente de cada proyecto.

| Configuración | Spring Boot (`clever-growth`) | Node.js (`meticulous-solace`) |
|---|---|---|
| Root Directory | `/servicio-principal` | `/servicio-auxiliar` |
| Build | Detección del proyecto Maven / Java | Detección de `package.json` |
| Start | Arranque de la aplicación Spring Boot | `npm start` |
| Puerto público de destino | 8080 | 8080 (según la captura de Railway) |
| Dominio | Public Networking | Public Networking |

En Spring Boot se configuraron las siguientes variables en Railway, dentro del servicio `clever-growth`. Las referencias de MySQL permiten utilizar la red privada del proyecto.

```dotenv
DB_HOST=${{MySQL.MYSQLHOST}}
DB_PORT=${{MySQL.MYSQLPORT}}
DB_NAME=${{MySQL.MYSQLDATABASE}}
DB_USER=${{MySQL.MYSQLUSER}}
DB_PASS=${{MySQL.MYSQLPASSWORD}}
API_USER=REEMPLAZAR_CON_USUARIO_DE_PRUEBA
API_PASS=REEMPLAZAR_CON_CONTRASENA_DE_PRUEBA
AUX_URL=https://meticulous-solace-production-676951a4.up.railway.app
PORT=8080
```

Los valores de ejemplo deben reemplazarse en Railway, no en el repositorio. Para Node.js se usa el puerto asignado por Railway (debe coincidir con su Target Port). Node.js no necesita credenciales de MySQL.

Una vez aplicadas las variables y desplegados los servicios, se comprobó que MySQL y los dos servicios aparecían en estado Online. El endpoint público `/products` devolvió seis productos con su descuento incluido.

### Ejecutar Spring localmente (opcional)

1. Abrir `servicio-principal` como proyecto Maven en IntelliJ y seleccionar JDK 21.
2. En `Run > Edit Configurations > Environment variables`, definir `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASS`, `API_USER`, `API_PASS` y, si procede, `AUX_URL`.
3. Si se usa MySQL de Railway desde la computadora, utilizar el host y puerto públicos o un túnel; el host privado de Railway no funciona directamente desde el equipo local. No exponer la base de datos públicamente si ya no se necesita ese acceso.
4. Ejecutar `ProductosApplication.java` con el botón Run. La API local estará en `http://localhost:8080` por defecto.
5. Comprobar que Hibernate conecte con MySQL y que el servidor inicie correctamente.

## 9. Configuración y ejecución del bot de Telegram

El bot se desarrolló a partir de la plantilla Java de clase, adaptando la URL de la API y la lógica de los comandos. Se ejecuta exclusivamente en la computadora del alumno.

### Requisitos

- IntelliJ IDEA, JDK 17 o superior (se puede utilizar JDK 21) y Maven.
- Conexión a internet y un bot registrado en BotFather.
- Servicio principal accesible mediante su dominio público.

### Pasos para encender el bot

1. Abrir la carpeta `bot-telegram` en IntelliJ IDEA y cargar su `pom.xml` como proyecto Maven.
2. Recargar las dependencias de Maven para que se reconozcan `org.telegram` y `org.json`.
3. En `ConexionBot.java`, colocar el username real del bot en `getBotUsername()`, sin el símbolo `@`.
4. Crear el archivo local `token.txt` junto al `pom.xml` y colocar únicamente el token entregado por BotFather.
5. Crear `credenciales.txt` en esa misma carpeta. Escribir el usuario y contraseña de Basic Auth en una sola línea, con el formato `usuario:contraseña`.
6. Configurar `ClienteApi.java` con la dirección pública de Spring Boot:

   ```java
   public static final String URL_BASE =
       "https://clever-growth-production-893e0d32.up.railway.app";
   ```

   No añadir `/products` ni una diagonal al final de la URL.
7. Ejecutar `Main.java` y comprobar el mensaje `Bot encendido. Escríbele desde Telegram.`
8. Abrir el chat del bot y escribir los comandos de la siguiente sección. Mantener `Main.java` ejecutándose durante la revisión.

Los servicios Spring y Node.js no necesitan ejecutarse localmente cuando ya están publicados.

### Clases del bot

| Clase | Función |
|---|---|
| `Main` | Registra el bot y lo deja escuchando mensajes |
| `ConexionBot` | Recibe actualizaciones y envía respuestas por Telegram |
| `LogicaBot` | Interpreta los comandos, valida parámetros y formatea resultados |
| `ClienteApi` | Envía GET públicos y POST con Basic Auth usando `HttpClient` |
| `ModoConsola` | Permite probar la lógica sin abrir Telegram |

### Comandos

| Comando | Función | Petición al principal |
|---|---|---|
| `listar` | Mostrar productos, precios y descuentos | GET `/products` |
| `buscar 1` | Buscar un producto por ID | GET `/products/1` |
| `categorias` | Mostrar las categorías con sus productos | GET `/categories` y GET `/categories/{id}/products` |
| `agregar Audifonos\|500\|10\|1` | Crear un producto | POST `/products` con Basic Auth |

Formato del comando de creación:

```text
agregar nombre|precio|stock|categoriaId
```

El ID de categoría debe existir. Si no se encuentra el producto, se muestra un mensaje claro; si la API no responde, se informa al usuario en vez de cerrar el bot.

**Limitación de seguridad:** la plantilla base no restringe los chats que pueden enviar comandos. Antes de publicar el bot a terceros, restringir `agregar` a los chats autorizados, ya que el bot conoce las credenciales de escritura.

## 10. Pruebas y evidencias

Usar la URL pública del principal en Postman, no `localhost`. Seleccionar `No Auth` para los GET; para los POST elegir `Basic Auth` y `Body > raw > JSON`.

| Prueba | Resultado esperado | Evidencia disponible |
|---|---|---|
| GET `/products` | 200 y catálogo | Catálogo visible en navegador |
| GET `/products/1` | 200 y producto | Pendiente de adjuntar captura final |
| GET `/products/99999` | 404 si no existe | Pendiente de adjuntar captura final |
| GET `/categories/1/products` | 200 y productos de la categoría | Pendiente de adjuntar captura final |
| GET `/categories/99999/products` | 404 si no existe | Pendiente de verificar/documentar |
| POST `/products` sin credenciales | 401 | Pendiente de adjuntar captura final |
| POST `/products` con credenciales incorrectas | 401 | Pendiente de adjuntar captura final |
| POST `/products` con credenciales correctas | 201 | Pendiente de adjuntar captura final |
| POST válido en autenticación, pero con datos faltantes | 400 | Pendiente de verificar/documentar |
| GET auxiliar, precio 1000 y Electronica | 200, 12%, precio final 880 | Captura de Postman |
| GET principal con descuento | 200 y campos de descuento | Captura del navegador |
| GET principal con auxiliar no disponible | 200 sin descuento | Pendiente de documentar prueba final |
| Telegram: `listar`, `buscar`, `categorias`, `agregar` | Respuestas correctas | Pendiente de adjuntar capturas finales |
| Despliegue en Railway | Servicios y MySQL Online | Captura del proyecto Railway |

El reporte de evidencias se entrega por separado. Las pruebas marcadas como pendientes no se presentan como verificadas con las capturas disponibles.

## 11. Problemas encontrados y soluciones

| Problema | Solución aplicada o medida de diagnóstico |
|---|---|
| Imports de Telegram y JSON no reconocidos | Abrir el bot como proyecto Maven y recargar dependencias |
| `URI with undefined scheme` | Agregar `https://` al dominio público en `ClienteApi.java` |
| `Could not resolve placeholder 'API_PASS'` | Configurar las variables de entorno del servicio Spring en Railway |
| `404 Not Found` de Railway y servicio `Crashed` | Revisar despliegue y registros de inicialización; aplicar configuración faltante |
| `502 Bad Gateway` durante el arranque | Verificar el estado del nuevo despliegue y que `PORT` coincida con el Target Port |
| Descuentos ausentes | Revisar que `AUX_URL` incluya `https://` y apunte al auxiliar, no al principal |

Después de configurar las variables y completar el despliegue, se obtuvo el catálogo público con productos y descuentos. Los cambios locales deben subirse a GitHub para que Railway pueda desplegar la versión correspondiente.

## 12. Seguridad y control de versiones

El archivo `.gitignore` debe incluir como mínimo:

```gitignore
token.txt
credenciales.txt
.env
.env.local
.idea/
*.iml
target/
node_modules/
```

No subir contraseñas de MySQL, tokens ni archivos locales de credenciales. Si algún secreto se publicó anteriormente, cambiarlo. Antes de cada commit, comprobar `git status` y revisar los archivos que se van a subir.

Para actualizar el repositorio, desde su raíz:

```bash
git status
git add servicio-principal servicio-auxiliar bot-telegram README.md .gitignore
git status
git commit -m "Actualizacion del proyecto integrador"
git push origin main
```

Si el despliegue automático está habilitado, Railway utilizará los cambios de la rama conectada. Verificar el resultado en Deployments y repetir las pruebas públicas.

## 13. Material de apoyo

- [Plantillas de la integradora](https://github.com/elielrodriguez03/plantillas-integradora-web).
- [Bot base de Telegram](https://github.com/elielrodriguez03/base-bot-telegram-web).

Se utilizaron como referencia y se adaptaron al dominio de tienda en línea en un repositorio propio.

## 14. Conclusión

El proyecto integra una API REST con persistencia en MySQL, un servicio de descuentos independiente y un bot Java que consume la API mediante HTTP. El despliegue de los dos servicios en Railway permite consultar el catálogo desde fuera de la computadora. Se comprobó la respuesta pública de productos con los descuentos incluidos; la revisión final debe completar las pruebas de autenticación, tolerancia a fallos y los cuatro comandos de Telegram.
