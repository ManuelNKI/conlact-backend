# BE-24 — Correo transaccional

`EmailNotificationService` implementa `IEmailService` y renderiza HTML con Thymeleaf. Delega la entrega al puerto `EmailTransport`. `GmailApiEmailTransport` envía mensajes por HTTPS y `SmtpEmailTransport` usa `JavaMailSender`.

## Uso desde otro servicio de Spring

Inyectar `IEmailService` por constructor y llamar:

```java
CompletableFuture<Void> delivery = emailService.sendEmail(new TemplatedEmail(
        "cliente@example.com",
        "Recibimos tu pedido CON-1001",
        EmailTemplate.ORDER_RECEIVED,
        Map.of("customerName", "María", "orderNumber", "CON-1001", "total", new BigDecimal("12.50"))
));
```

La llamada se ejecuta mediante `@Async("mailTaskExecutor")` en un hilo `mail-*`. El llamador puede registrar `whenComplete(...)` para observar el resultado sin bloquear la petición HTTP. El futuro se completa cuando el proveedor acepta el mensaje o termina con `EmailDeliveryException` si el envío falla.

El método debe invocarse a través del bean inyectado de Spring. Una llamada interna a un método de la misma instancia no pasa por el proxy asíncrono. Contacto/pedidos deben disparar la notificación después de confirmar la transacción de negocio, para no notificar operaciones revertidas.

El executor tiene 2 hilos base, máximo 4 y cola de 100 tareas. Si se satura rechaza nuevas tareas; el llamador debe tratar ese rechazo. La cola vive en memoria y no proporciona persistencia, reintentos automáticos ni garantía de entrega ante un cierre inesperado. En el cierre normal se esperan hasta 15 segundos para completar tareas pendientes.

## Plantillas

| Enum | Uso | Variables obligatorias | Opcionales |
| --- | --- | --- | --- |
| `NOTIFICATION` | Aviso general | `title`, `message` | `recipientName`, `actionUrl`, `actionLabel` |
| `CONTACT_NOTIFICATION` | Contacto al administrador | `contactName`, `contactEmail`, `message` | `phone`, `contactSubject` |
| `ORDER_RECEIVED` | Pedido recibido al comprador | `customerName`, `orderNumber`, `total` | `actionUrl` |
| `ORDER_STATUS` | Pago verificado o despacho | `customerName`, `orderNumber`, `status` | `message`, `actionUrl` |
| `PASSWORD_RESET_CODE` | Recuperación de contraseña | `userName`, `resetCode`, `expirationMinutes` | |
| `EMAIL_CHANGE_CODE` | Verificación de nuevo correo | `userName`, `verificationCode`, `newEmail`, `expirationMinutes` | |

Los HTML están en `src/main/resources/templates/email`. El enum define las plantillas disponibles. Se usa `th:text`, que escapa contenido, y codificación UTF-8. La solicitud copia sus variables antes de encolarse. Valida el destinatario, el asunto, las variables obligatorias y los enlaces HTTP/HTTPS.

## Configuración

`MAIL_ENABLED=false` permite arrancar y desarrollar sin credenciales. Al habilitar el correo, `MAIL_PROVIDER` selecciona el transporte. Se puede guardar la configuración en el `.env` privado del backend o pasarla como variables de entorno en el hosting.

### Gmail API (predeterminado)

1. En el proyecto de Google Cloud del equipo, habilita Gmail API y configura la audiencia de Google Auth Platform. El permiso requerido es `https://www.googleapis.com/auth/gmail.send`. Para un proyecto externo, revisa los requisitos de publicación y verificación. En estado **Testing**, el *refresh token* para este permiso vence a los 7 días. [Permisos de Gmail](https://developers.google.com/workspace/gmail/api/auth/scopes) · [Vencimiento del token](https://developers.google.com/identity/protocols/oauth2#expiration)
2. Crea un cliente OAuth de tipo **Web application**. Para obtener el token en [OAuth 2.0 Playground](https://developers.google.com/oauthplayground/), añade `https://developers.google.com/oauthplayground` a sus URI de redirección autorizados.
3. En el Playground, abre la configuración, marca **Use your own OAuth credentials** y usa el ID y secreto de ese cliente. Selecciona **Server-side** y **Offline**. Ingresa el permiso `https://www.googleapis.com/auth/gmail.send`, autoriza con la cuenta remitente y elige **Exchange authorization code for tokens**. Guarda el *refresh token* como secreto del backend. Usar el cliente propio evita la revocación automática de 24 horas que aplica a los tokens del cliente del Playground.

```dotenv
MAIL_ENABLED=true
MAIL_PROVIDER=gmail
MAIL_FROM=cuenta-del-equipo@gmail.com
MAIL_FROM_NAME=CONLAC-T
MAIL_ADMIN_RECIPIENT=operaciones@example.com
GMAIL_CLIENT_ID=cliente-del-equipo.apps.googleusercontent.com
GMAIL_CLIENT_SECRET=secreto-del-cliente
GMAIL_REFRESH_TOKEN=token-de-renovacion
```

`MAIL_FROM` debe ser la cuenta que autorizó el envío o un alias habilitado en Gmail. Spring comprueba la presencia de la configuración al arrancar con Gmail habilitado. El adaptador solicita el token de acceso en el primer envío y lo reutiliza hasta poco antes de que venza. Si Gmail rechaza el envío con HTTP 401, renueva el token y repite el envío una vez. El servidor necesita salida HTTPS a `oauth2.googleapis.com` y `gmail.googleapis.com`.

### SMTP

Para continuar con una instalación SMTP existente, agrega `MAIL_PROVIDER=smtp` antes de actualizar el backend y conserva las credenciales SMTP. Ejemplo con STARTTLS:

```dotenv
MAIL_ENABLED=true
MAIL_PROVIDER=smtp
MAIL_FROM=notificaciones@tu-dominio.example
MAIL_FROM_NAME=CONLAC-T
SMTP_HOST=smtp.tu-proveedor.example
SMTP_PORT=587
SMTP_USERNAME=usuario_smtp
SMTP_PASSWORD=clave_privada
SMTP_AUTH=true
SMTP_STARTTLS_ENABLED=true
SMTP_SSL_ENABLED=false
```

Para SMTP con TLS implícito, usar el puerto indicado por el proveedor (habitualmente 465), `SMTP_SSL_ENABLED=true` y `SMTP_STARTTLS_ENABLED=false`. Para un servidor local sin autenticación, usar sus datos y dejar ambas opciones TLS y `SMTP_AUTH` en false. No combinar TLS implícito con STARTTLS. Los timeouts de conexión, lectura y escritura son 5 segundos; habilitar STARTTLS también lo exige.

El remitente debe estar permitido por el proveedor. `.env` está ignorado por Git; no incluir credenciales en código, plantillas, Postman ni commits. Este módulo no envía correos automáticamente al crear testimonios.

## Flujos de envío

Contacto y pedidos generan eventos después de confirmar sus transacciones. Las notificaciones se guardan en la cola persistente (`email_outbox`), que procesa envíos pendientes y reintentos mediante el proveedor configurado. Contacto se dirige a `MAIL_ADMIN_RECIPIENT` o, si se omite, a `MAIL_FROM`.

Los códigos de recuperación de contraseña y cambio de correo se envían de forma síncrona. La operación solo puede confirmar que el código se envió después de que el proveedor acepta el mensaje.

## Verificación

Las pruebas simulan Google y SMTP. Cubren selección del proveedor, formato MIME, renovación del token, fallos de entrega y plantillas. Para verificar la entrega real después de configurar el hosting, solicita un código de recuperación con una cuenta de prueba y úsalo. Envía también un formulario de contacto y comprueba que llegue al buzón administrativo y que la cola registre el envío como `SENT`.
