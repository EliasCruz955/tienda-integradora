# Bot base para la integradora

Este proyecto es SOLO el bot de Telegram. Trae la conexion lista y una
logica de ECO: el bot responde exactamente lo mismo que le escribas.
Con eso compruebas hoy que tu bot quedo bien configurado.

Los servicios (tu API principal y tu servicio auxiliar) los vas a
construir tu, en otros proyectos. Cuando existan, este bot les va a
pedir los datos con la clase `ClienteApi`, que ya viene incluida.

## Paso 1: crea tu bot con BotFather

1. En Telegram busca a **BotFather** y mandale `/newbot`.
2. Te pide un nombre para el bot (el que quieras) y un username, que
   debe terminar en `bot` (ejemplo: `tienda_juan_bot`).
3. BotFather te entrega un **token**. Guardalo, es la llave de tu bot.

Ojo: el token es secreto. No lo subas a GitHub ni lo pases por chats.

## Paso 2: pon el token en su archivo

Crea un archivo llamado `token.txt` junto al `pom.xml` (en la carpeta
principal del proyecto) y pega el token en una sola linea, sin espacios.

Ese archivo NO se sube a GitHub: ya esta en el `.gitignore`.

## Paso 3: pon el nombre de tu bot

En `src/main/java/bot/ConexionBot.java` hay UNA linea marcada: ahi va
el username de tu bot, sin la @. Es la unica linea de ese archivo que
se cambia.

## Paso 4: corre el bot

Corre la clase `Main`. En la terminal debe decir:

```
Bot encendido. Escribele desde Telegram.
```

El programa se queda corriendo: mientras este encendido, tu bot
responde. Si lo detienes, el bot se apaga.

## Paso 5: pruebalo

Busca tu bot en Telegram, escribele cualquier cosa y te tiene que
regresar exactamente lo mismo. Si responde, tu bot ya quedo.

## Probar sin Telegram

Corre la clase `ModoConsola` y platica con el bot en la terminal.
Sirve para probar la logica sin depender de Telegram.

## Que se toca y que no

| Archivo | ¿Se toca? |
| --- | --- |
| `LogicaBot.java` | Si, es tuyo. Hoy es un eco; aqui va la logica de tu integradora. |
| `ConexionBot.java` | Solo la linea marcada con el nombre de tu bot. |
| `ClienteApi.java` | No por ahora. Es el ayudante que habla con tu API; se usa desde `LogicaBot`. |
| `Main.java` y `ModoConsola.java` | No. Son el arranque. |

## Para despues: credenciales.txt

Cuando tu API exista y quieras crear datos desde el bot (el POST con
Basic Auth), vas a crear el archivo `credenciales.txt` junto al
`pom.xml`, copiando `credenciales.txt.example`, con tu usuario y
contrasena en una linea. Tambien esta en el `.gitignore`.
