# Cómo funciona la API de tickets

Piensa en este caso: llega un reporte porque un router no enciende. La API recibe los datos en un JSON, los revisa y guarda el ticket para que puedas consultarlo después. La primera vez, abre `TicketController.java` y sigue un solo recorrido: el de crear un ticket.

## De un POST a una fila en MySQL

La petición es `POST /api/tickets` con `Content-Type: application/json` y este cuerpo:

```json
{
  "title": "Sin conexión a internet",
  "description": "Caso ficticio: el router no enciende.",
  "status": "OPEN",
  "priority": "HIGH"
}
```

1. **Spring encuentra la ruta.** En `TicketController`, `@RequestMapping("/api/tickets")` fija la ruta base. `@PostMapping` indica que el método `create` atiende un `POST` en esa ruta.
2. **Spring lee el JSON.** `@RequestBody` indica de dónde tomar los datos. Spring usa Jackson para convertir el JSON a un `TicketRequest`, un `record` de Java que agrupa los cuatro campos. `Status` y `Priority` son listas cerradas de opciones (`enum`). No hay un campo `id` en lo que recibimos.
3. **Se revisan los datos.** `@Valid` aplica las anotaciones de `TicketRequest`: el título y la descripción no pueden estar en blanco ni pasar sus límites; el estado y la prioridad son obligatorios. Si el JSON está mal formado, el estado no existe o falta un campo obligatorio, Spring responde `400` antes de llamar a `create`.
4. **Se prepara la entidad.** Con datos válidos, `create` construye un `Ticket` a partir de `TicketRequest`. `Ticket` es lo que JPA sabe guardar como fila de la tabla `tickets`. El DTO describe lo que llega por HTTP; la entidad describe lo que se guarda.
5. **Se escribe la fila.** El controlador llama a `repository.save(...)`. `TicketRepository` extiende `JpaRepository`: Spring Data crea la implementación. JPA, mediante Hibernate, envía el `INSERT` a MySQL con ayuda del conector. MySQL genera el `id` con `AUTO_INCREMENT`; el objeto guardado ya trae ese valor. `@Enumerated(EnumType.STRING)` guarda el nombre de las opciones, por ejemplo `OPEN`, no su posición numérica.
6. **La API responde.** `create` devuelve `201 Created`, el ticket guardado en JSON y una cabecera `Location` con su ruta. Si le asignaron el ID `7`, la cabecera será `/api/tickets/7`. Un `GET` a esa ruta debería devolver ese ticket con `200`.

En el perfil `demo`, los `GET` siguen el mismo recorrido de lectura, pero consultan H2 en memoria con ejemplos cargados al arrancar. Si envías un `POST` válido, `checkWritesAllowed()` devuelve `403` antes de guardar. Usa MySQL en local para practicar el recorrido completo de arriba.

## Qué hace cada clase

Los archivos Java están en `src/main/java/com/soporte/tickets/`.

| Clase o tipo | Qué hace y por qué existe |
| --- | --- |
| `TicketsApplication` | Punto de arranque. `main` inicia Spring Boot, el servidor HTTP y la configuración de la aplicación. |
| `HealthController` | Atiende `GET /health` y devuelve `{"status":"UP"}`. Sirve para comprobar que la aplicación responde, no para consultar la base de datos. |
| `TicketController` | Traduce peticiones HTTP en operaciones sobre tickets. Lee datos de la ruta o del cuerpo, llama al repositorio y devuelve la respuesta. |
| `TicketRequest` | Define los campos que el cliente puede enviar y sus reglas de validación. Es un DTO: un objeto para transportar datos. |
| `Ticket` | Entidad JPA. Una instancia obtenida de la base representa una fila de `tickets`. Conoce los campos y cómo actualizarlos desde una petición válida. |
| `TicketRepository` | Punto de acceso a la base para tickets. `JpaRepository<Ticket, Long>` indica el tipo de entidad y su tipo de ID. Trae operaciones como `findAll`, `findById`, `save` y `delete`. |
| `Status` | Limita los estados a `OPEN`, `IN_PROGRESS` y `CLOSED`. |
| `Priority` | Limita las prioridades a `LOW`, `MEDIUM` y `HIGH`. |

**¿Por qué no hay servicio?** Por ahora el CRUD guarda, consulta, reemplaza o borra. El controlador llama al repositorio para que el flujo se pueda leer de una vez. Si luego agregas una regla como "no se puede cerrar un ticket sin describir la solución", el servicio es un buen sitio para aplicarla; el controlador puede seguir ocupándose de HTTP. También podemos separar la respuesta JSON de la entidad cuando sus campos ya no deban ser los mismos.

**¿Dónde está la configuración?** `application.properties` define la conexión local y lee `DB_PASSWORD` de la sesión. `sql/schema.sql` crea la tabla. Al arrancar, `ddl-auto=validate` comprueba que la tabla corresponda con la entidad. Para la demo, `application-demo.properties` cambia a H2 y usa `data-demo.sql` para cargar ejemplos. El `Dockerfile` permite arrancar ese perfil en un servidor sin exponer tu MySQL.

## Los códigos, con un caso concreto

| Código | Qué significa aquí | Ejemplo |
| --- | --- | --- |
| `200 OK` | La operación funcionó y devuelve datos. | `GET /api/tickets/7` trae el ticket 7; `PUT` válido devuelve el ticket actualizado. |
| `201 Created` | Se creó un registro. | `POST /api/tickets` devuelve el ticket nuevo y su `Location`. |
| `204 No Content` | La operación funcionó y no devuelve cuerpo. | `DELETE /api/tickets/7` borró ese registro. |
| `400 Bad Request` | La petición no cumple el formato o las reglas de entrada. | `POST` con `title` vacío o `priority: "URGENT"`. |
| `404 Not Found` | No se encontró el ticket solicitado. | `GET /api/tickets/7` después de borrarlo. |
| `403 Forbidden` | La operación se entiende, pero la demo no permite escribir. | `DELETE /api/tickets/7` en el perfil `demo`. |

## Preguntas que deberías poder responder en una entrevista

Tapa la columna de respuestas y explícalas con tus propias palabras. Si alguna cuesta, vuelve al archivo indicado y prueba un cambio pequeño.

| Pregunta | Respuesta corta |
| --- | --- |
| ¿Qué pasa si envío un `POST` sin título? | `@Valid` aplica `@NotBlank`. Recibo `400` antes de entrar al método y no se escribe ninguna fila. |
| ¿Por qué `TicketRequest` y `Ticket` son distintos? | Uno define lo que permito recibir. El otro representa lo que guardo, incluido el ID que genera MySQL. |
| ¿Dónde está el SQL de `save`? | No lo escribí a mano. Spring Data usa JPA y Hibernate traduce el guardado a SQL. El esquema sí está escrito en `sql/schema.sql`. |
| ¿Quién genera el ID? | MySQL, con `AUTO_INCREMENT`. JPA lo recupera cuando guarda la entidad. |
| ¿Cómo cambiarías solo el estado? | Hoy `PUT` reemplaza los cuatro campos. Agregaría un `PATCH` con una petición que solo acepte estado si quisiera actualizar únicamente ese campo. |
| ¿Cuándo separarías un servicio? | Cuando haya reglas de negocio que valga la pena probar y reutilizar por fuera del controlador, como impedir cerrar un ticket sin solución. |
| ¿Qué cambia entre local y demo? | Local usa MySQL y deja escribir. Demo usa H2 en memoria, trae ejemplos, no permite escribir y se reinicia al apagarla. |
| ¿La API está lista para producción? | No. No tiene cuentas ni permisos; la demo solo muestra datos ficticios. |

Prueba de 10 minutos: en local, crea un ticket con título vacío y comprueba el `400`. Corrígelo, comprueba el `201` y abre el enlace de `Location`. Luego sigue con el dedo qué clase leyó los datos, cuál los validó y cuál pidió guardarlos.
