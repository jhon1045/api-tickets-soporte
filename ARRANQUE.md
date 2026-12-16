# Arranque local

Primera meta: que `/health` responda. Luego crea un ticket de prueba para comprobar que la API guarda datos en MySQL.

## 1. Revisa si tienes Java

Abre PowerShell en Windows o la Terminal en macOS/Linux y ejecuta:

```text
java -version
javac -version
```

Si ambos muestran `17`, sigue al paso 2. `javac` es el compilador. Si no aparece, o tienes otra versión y quieres seguir esta guía tal cual, descarga [Eclipse Temurin JDK 17](https://adoptium.net/temurin/releases/?version=17). Selecciona tu sistema y arquitectura. Elige **JDK**, no JRE.

En Windows, si el instalador muestra las opciones `PATH` y `JAVA_HOME`, actívalas. En macOS/Linux puedes seguir la [guía de instalación de Temurin](https://adoptium.net/installation/). Cierra y abre la terminal y repite los dos comandos. Si apuntan a otra versión, no desinstales nada todavía: revisa qué JDK está usando la terminal.

## 2. Instala o abre MySQL Server

Usa [MySQL Community Server 8.4 LTS](https://dev.mysql.com/downloads/mysql/8.4.html) si no lo tienes. En Windows puedes elegir el MSI y seguir el configurador de MySQL. Conserva el puerto `3306` si está libre y elige una contraseña para la cuenta de administración (`root`). El servidor debe quedar iniciado. Si ya tienes MySQL Server, comprueba la versión con `SELECT VERSION();` en una conexión abierta antes de instalar otro.

MySQL Workbench es opcional: permite ejecutar SQL, pero no reemplaza al servidor.

## 3. Crea la base y el usuario de la aplicación

Descomprime el ZIP y abre una terminal en la carpeta `soporte-tickets`, donde ves `pom.xml`.

```text
mysql -u root -p
```

Cuando pida la contraseña, escribe la de administración. Ya dentro de MySQL, ejecuta esta línea para cargar el esquema:

```sql
SOURCE sql/schema.sql;
```

Ahora ejecuta estas dos sentencias. Cambia `REEMPLAZA_ESTE_TEXTO` por una contraseña local distinta de la de `root`; para este ejemplo puedes usar una larga de letras y números, sin comillas ni espacios.

```sql
CREATE USER 'tickets_app'@'127.0.0.1' IDENTIFIED BY 'REEMPLAZA_ESTE_TEXTO';
GRANT SELECT, INSERT, UPDATE, DELETE ON soporte_tickets.* TO 'tickets_app'@'127.0.0.1';
```

Si Windows no encuentra `mysql`, busca `mysql.exe` en la carpeta `bin` donde instalaste MySQL. Desde PowerShell, estando en `soporte-tickets`, ejecuta `& "ruta\a\mysql.exe" -u root -p` con su ruta real. Si prefieres Workbench, conéctate como administrador, abre y ejecuta `sql/schema.sql` completo, y ejecuta las dos sentencias del usuario en otra pestaña SQL. No guardes esa pestaña ni pegues tu contraseña en GitHub o en el chat. Si ya existe `tickets_app`, verifica que es de este proyecto antes de reutilizarlo o cambiarlo.

## 4. Arranca Spring Boot

Vuelve a la terminal del sistema (`exit` si estás en el cliente MySQL). En la carpeta con `pom.xml`, usa **solo** el bloque de tu sistema. La primera vez el proyecto necesita internet para descargar Maven y las dependencias.

**Windows, PowerShell:**

```powershell
$env:DB_PASSWORD = Read-Host 'Contraseña de tickets_app'
.\mvnw.cmd spring-boot:run
```

**macOS o Linux, Bash** (si usas otra consola, escribe `bash` primero):

```bash
read -rs -p 'Contraseña de tickets_app: ' DB_PASSWORD; printf '\n'
export DB_PASSWORD
./mvnw spring-boot:run
```

Usa la contraseña de `tickets_app`, no la de `root`. Si PowerShell muestra lo que escribes, hazlo sin compartir pantalla. No guardes la contraseña en `application.properties`.

## 5. Comprueba que responde

Deja la aplicación abierta y entra a [http://127.0.0.1:8080/health](http://127.0.0.1:8080/health) en el navegador. Debes ver `{"status":"UP"}`. Abre [http://127.0.0.1:8080/api/tickets](http://127.0.0.1:8080/api/tickets); en una base vacía verás `[]`.

## 6. Crea un ticket de prueba

Escribe estos comandos en **otra** terminal, sin cerrar la aplicación.

**PowerShell:**

```powershell
$ticket = @{
    title = 'Sin internet'
    description = 'Caso ficticio'
    status = 'OPEN'
    priority = 'HIGH'
} | ConvertTo-Json
$params = @{
    Method = 'Post'
    Uri = 'http://127.0.0.1:8080/api/tickets'
    ContentType = 'application/json'
    Body = $ticket
}
Invoke-RestMethod @params
```

**Bash:**

```bash
curl -i http://127.0.0.1:8080/api/tickets \
  -H 'Content-Type: application/json' \
  -d '{
    "title": "Sin internet",
    "description": "Caso ficticio",
    "status": "OPEN",
    "priority": "HIGH"
  }'
```

La respuesta incluye el ID. Actualiza la lista del navegador y confirma que aparece. Cuando acabes, para el servidor con `Ctrl+C` en la primera terminal y ciérrala para quitar de esa sesión la variable con la contraseña.

### Si algo falla

| Si ves... | Revisa... |
| --- | --- |
| `java` o `javac` no se reconoce | Instalaste el JDK (no solo el JRE) y abriste una terminal nueva. |
| `Permission denied` al usar `./mvnw` | Ejecuta `chmod +x mvnw` y vuelve a intentar. |
| `Access denied` | Usas la contraseña del usuario correcto y corriste las dos sentencias del paso 3. |
| `Communications link failure` | MySQL está iniciado y escucha en `3306`. Si elegiste otro puerto, cambia la conexión con la variable `DB_URL`. |
| `Unknown database` o `missing table` | Ejecutaste `sql/schema.sql` en el mismo servidor al que apunta la aplicación. |
| El puerto `8080` está ocupado | Antes de volver a arrancar, prueba `$env:PORT = '8081'` en PowerShell o `export PORT=8081` en Bash. Abre entonces `/health` en `8081`. |
