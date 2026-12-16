# API de tickets de soporte

API REST local para registrar incidentes ficticios, como una caída de internet. Permite crear, listar, consultar, actualizar y borrar tickets. Usa Java 17, Spring Boot 3.5.16, Maven y MySQL 8.4.

Este proyecto es una base de práctica, no un proyecto terminado de portafolio. Los datos de ejemplo son inventados. No uses nombres, cuentas ni datos de clientes reales.

## Cómo correrlo

Sigue la [guía de arranque](ARRANQUE.md). Para recorrer el código, abre [Cómo funciona](COMO-FUNCIONA.md). Comprueba Java, prepara MySQL con `sql/schema.sql`, configura `DB_PASSWORD` y ejecuta `mvnw` desde la carpeta del proyecto. No necesitas instalar Maven por separado.

## Rutas

Cuando la aplicación esté encendida, la dirección es `http://127.0.0.1:8080`.

| Método | Ruta | Respuesta exitosa |
| --- | --- | --- |
| GET | `/health` | `200`, la aplicación responde |
| GET | `/api/tickets` | `200`, lista de tickets por ID ascendente |
| POST | `/api/tickets` | `201`, ticket creado y su ruta en `Location` |
| GET | `/api/tickets/{id}` | `200`, ticket encontrado |
| PUT | `/api/tickets/{id}` | `200`, ticket actualizado |
| DELETE | `/api/tickets/{id}` | `204`, ticket borrado, sin cuerpo |

`POST` y `PUT` reciben los cuatro campos:

```json
{
  "title": "Sin conexión a internet",
  "description": "El router no enciende; caso ficticio.",
  "status": "OPEN",
  "priority": "HIGH"
}
```

- Estados: `OPEN`, `IN_PROGRESS`, `CLOSED`. Prioridades: `LOW`, `MEDIUM`, `HIGH`.
- `PUT` reemplaza los cuatro campos. Si solo cambia el estado, vuelve a enviar los otros tres sin cambios.
- Un título o una descripción en blanco, una opción desconocida o un campo obligatorio ausente devuelven `400`. Los máximos son 120 caracteres para el título y 2000 para la descripción.
- Consultar, actualizar o borrar un ID que no existe devuelve `404` (con un cuerpo válido en `PUT`).
- `/health` comprueba que la API responde. No vuelve a consultar MySQL en cada petición.

## Demo con datos de ejemplo

El perfil `demo` usa una base H2 en memoria y carga tres casos inventados al arrancar. No se conecta a tu MySQL. La demo es de solo lectura: `GET` funciona y los intentos válidos de crear, editar o borrar devuelven `403`. Los datos no se conservan al apagarla. Para practicar el CRUD completo, usa la configuración local con MySQL.

Para ejecutar la demo en tu máquina, usa `./mvnw spring-boot:run -Dspring-boot.run.profiles=demo` en Bash. En PowerShell, usa `.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=demo'`. Ambas versiones quedan accesibles en `http://127.0.0.1:8080` de forma predeterminada.

El `Dockerfile` prepara el perfil `demo` para un servidor. Separa la compilación de la ejecución y no necesita tus credenciales de MySQL.

## Qué aprender y cómo comprobarlo

1. **HTTP:** `TicketController` recibe la petición y decide si devuelve, por ejemplo, `201` o `404`. Busca la línea que arma `Location` y explica de dónde sale el ID.
2. **Validación:** `TicketRequest` es un `record`, una forma breve de agrupar los campos que llegan en el JSON. `@Valid` aplica sus reglas antes de entrar al método. Prueba un título vacío y explica por qué no se guarda.
3. **Persistencia:** `Ticket` representa una fila y `TicketRepository` da acceso a métodos como `save()` y `findById()`. MySQL genera el ID. `ddl-auto=validate` comprueba el esquema al iniciar; la aplicación no crea ni cambia tablas.

La base devuelve `Ticket` directamente y el controlador usa el repositorio sin una capa de servicio. Está bien para leer el flujo inicial. Cuando haya reglas de negocio, las pondremos en un servicio para que el controlador siga ocupándose de HTTP. No hay autenticación. En tu máquina escucha solo en el propio equipo; el contenedor usa el perfil público de solo lectura. No uses ninguna de las dos versiones para atender clientes reales.

## Plan de trabajo (5 sesiones)

| Sesión | Qué construimos juntos | Cuándo damos el paso por hecho |
| --- | --- | --- |
| 1. Primera petición | Configurar Java y MySQL, arrancar y reescribir el método de `/health`. | Puedes cambiar la respuesta y explicar qué hacen `@RestController` y `@GetMapping`. |
| 2. Crear y consultar | Reproducir `POST` y `GET`. Seguir el camino desde el JSON hasta la tabla. | Creas un ticket, lo consultas por ID y muestras la fila en MySQL. |
| 3. Mover un ticket | Cambiar estado y prioridad con `PUT`, practicar `400`/`404` y borrar un ticket de prueba. | Explicas `PUT` frente a `PATCH` y sacas al servicio una regla sencilla, si hace falta. |
| 4. Comentarios | Agregar una tabla de comentarios, con una llave foránea al ticket, y rutas para agregar y listar. | Puedes explicar por qué un ticket tiene varios comentarios y qué pasa con un ID inexistente. |
| 5. Portafolio | Escribir un par de pruebas, documentar decisiones y preparar GitHub. Swagger queda opcional. | Otra persona puede correrlo desde el README y tú puedes explicar tus cambios sin leer el código línea por línea. |

Antes de mostrarlo en una entrevista, ejecuta el proyecto con MySQL y reproduce al menos un endpoint sin copiarlo. No guardes contraseñas ni datos reales en el repositorio.
