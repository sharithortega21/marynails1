#  Mary Nails

24 de noviembre de 2026. Última actualización: 5 de diciembre de 2026.

## Taller aplicativo 1: Fundamentos de arquitectura

### 1. Descripción general sin nombres de tecnologías

Mary Nails es una aplicación web organizada en tres partes: una interfaz para que la usuaria gestione el negocio, una aplicación central que valida las reglas y expone operaciones remotas, y un almacenamiento persistente para citas, clientas, servicios, productos y finanzas.

### 2. Decisiones arquitectónicas tomadas

| Decisión | Alternativa descartada | Por qué | Qué nos cuesta |
|---|---|---|---|
| Separar la interfaz web y el servidor en dos proyectos | Una página tradicional generada en el servidor | Queremos navegar sin recargar todo | Manejar un contrato REST, CORS y dos estados separados |
| Una sola API para las operaciones del negocio | Que el frontend consulte la base de datos | La autenticación y las reglas quedan fuera de la interfaz | Un paso más de comunicación y diseñar los endpoints |
| Monolito modular, con módulos por tema | Microservicios | Somos un equipo pequeño y operamos un solo backend | Todos los módulos comparten proceso y despliegue |
| Controladores, servicios y repositorios en el backend | Poner toda la lógica en los controladores | Cada parte tiene su tarea y las reglas se pueden probar | Más clases y más pasos |
| PostgreSQL con migraciones Flyway | Una base embebida o cambiar el esquema a mano | Citas y movimientos necesitan relaciones confiables | Cuidar el orden de las migraciones |

### 3. Decisión más costosa de cambiar

Para el equipo, es haber elegido un solo backend con una sola base de datos.

Pasar a microservicios no sería mover carpetas. Habría que separar los datos, cambiar repositorios y transacciones, y decidir cómo hablan los servicios entre sí. También qué pasa si uno falla. Hoy no tenemos una necesidad que pague ese costo.

---

## Taller aplicativo 2: Plataformas

### 1. Plataformas utilizadas

#### Plataforma de ejecución

- Navegador web para ejecutar la interfaz de React.
- Máquina virtual de Java 21 para ejecutar Spring Boot.
- Linux administrado por la plataforma de despliegue del backend.
- PostgreSQL para almacenar y consultar datos.

#### Plataforma de desarrollo

- Java y Maven para compilar y ejecutar el backend.
- JavaScript, React y Vite para desarrollar y construir el frontend.
- JPA/Hibernate para traducir entidades a operaciones de persistencia.
- Flyway para versionar el esquema de la base de datos.
- Git y GitHub Actions para control de versiones e integración continua.

#### Plataforma de infraestructura

- Cloudflare Pages para publicar el frontend.
- Render mediante Docker para ejecutar el backend.
- Supabase para PostgreSQL y variables de conexión.
- HTTPS y variables de entorno para seguridad y configuración.

#### Plataforma de ecosistema

Actualmente Mary Nails no ofrece una plataforma pública para terceros. Sí puede aprovechar integraciones externas como enlaces a WhatsApp, herramientas de despliegue y proveedores cloud. El proyecto puede evolucionar hacia un ecosistema mediante una API documentada.

### 2. Aplicación o plataforma

Mary Nails es actualmente una aplicación, porque ofrece funciones terminadas a usuarios que administran el negocio: citas, clientas, servicios, inventario y finanzas.
Podría evolucionar hacia una plataforma si un catálogo y un conjunto de operaciones
estándar fueran reutilizados por varias peluquerías o integradores. En ese escenario se necesitarían separación de datos por negocio, API estable, versionado, roles, límites de uso y observabilidad.

La diferencia principal sería la intención: pasar de atender a una sola operación a ofrecer capacidades reutilizables a terceros.

### 3. Terceros y capacidades ofrecidas

| Tercero | Capacidad ofrecida |
|---|---|
| Sistemas de mensajería | Preparar recordatorios de citas, solo con permiso |
| Aplicaciones contables | Consultar ingresos, compras y gastos, solo con permiso |
| Páginas o aplicaciones externas | Consultar servicios, horario y disponibilidad |

Estas integraciones reducirían trabajo manual y permitirían construir aplicaciones nuevas sobre el núcleo de Mary Nails.

### 4. Propuesta de tres endpoints públicos

Son una idea para más adelante. Hoy no existen. Los tres son solo de consulta, porque las clientas no reservan solas: siguen escribiendo por WhatsApp y la cita la registra Mary.

#### `GET /api/publicos/servicios`

Muestra los servicios con sus datos públicos.

```json
[
  {
    "id": 3,
    "nombre": "Semipermanente caballero (manos y pies)",
    "precio": 40000,
    "duracionMin": 105
  }
]
```

#### `GET /api/publicos/servicios/{id}/disponibilidad?fecha=2026-12-21`

Muestra las horas libres de un servicio en una fecha. No muestra quién ocupa las otras.

#### `GET /api/publicos/horario`

Muestra los días y horas de atención, para consultarlos antes de escribir.

Aun siendo de consulta, habría que limitar las solicitudes y no entregar datos de clientas.

---

## Taller aplicativo 3: Atributos de calidad

### 1. Atributos seleccionados

#### Seguridad

Mary Nails administra información de clientas, citas, usuarios y movimientos financieros.
Por esta razón, la seguridad es crítica: el sistema debe impedir el acceso sin autenticación,
proteger las contraseñas y controlar las operaciones que realiza cada usuario.

Actualmente se utilizan autenticación con usuario y contraseña, contraseñas cifradas con
BCrypt y tokens JWT para las solicitudes posteriores al inicio de sesión.

#### Disponibilidad

La agenda debe poder consultarse durante el horario de atención, especialmente al recibir
clientas o gestionar una cita. Una caída prolongada impediría trabajar y podría producir
pérdida de turnos o sobrecitas.

Se prioriza mantener el backend disponible y mostrar mensajes claros cuando exista un fallo
de conexión. La base de datos debe contener la información persistida para recuperarla después
de reiniciar la aplicación.

#### Rendimiento

Mary y Sharith deben encontrar rápido lo que buscan, en el computador o en el celular.

El catálogo de productos se pide por páginas. La agenda todavía no.

### 2. Escenarios medibles

Las medidas son metas. Todavía nos falta comprobar las de disponibilidad y rendimiento. La respuesta 401 sin sesión sí tiene una prueba automática.

| Atributo | Estímulo | Entorno | Respuesta | Medida |
|---|---|---|---|---|
| Seguridad | Alguien sin sesión intenta ver o cambiar datos | Operación normal, desde un navegador o cliente HTTP | El sistema rechaza la solicitud y no cambia nada | El 100 % recibe `401 Unauthorized` |
| Disponibilidad | Mary abre la agenda en horario de trabajo | Backend y base de datos activos, conexión normal | Puede entrar y ver las citas | 99 % de solicitudes completadas en la jornada y recuperación en menos de 5 minutos |
| Rendimiento | Se busca entre 510 colores con filtros | Hasta 20 usuarios a la vez y conexión estable | El catálogo se actualiza sin recargar la página | 95 % de las búsquedas en menos de 2 segundos y sin errores internos |

### 3. Atributo dispuesto a sacrificar

Se está dispuesto a sacrificar inicialmente la máxima escalabilidad horizontal.

El proyecto tiene pocos usuarios concurrentes y funciona como un monolito modular desplegado
como una sola unidad. Implementar balanceadores de carga, varias instancias, réplicas de base
de datos y particionamiento distribuiría recursos innecesariamente en esta etapa.

Se acepta temporalmente que el sistema no esté preparado para crecer inmediatamente a cientos
o miles de usuarios simultáneos. Esta decisión permitirá mantener el desarrollo sencillo y
priorizar seguridad, disponibilidad y rendimiento para la operación actual.

---

## Taller aplicativo 4: Estilos y patrones

### 1. Estilos identificados en Mary Nails

#### Cliente-servidor

Mary Nails separa el navegador del backend.

- El frontend se ejecuta en `frontend/` y comunica con la API por `fetch`.
- El backend expone recursos HTTP bajo `/api/...`.
- PostgreSQL solo es accedido por Spring Data JPA desde el backend.
- `frontend/src/api.js` contiene el cliente HTTP y adjunta el JWT a las solicitudes privadas.

Ejemplo real: `ServicioController` recibe `POST /api/servicios`, `ServicioService` valida la regla y `ServicioRepository` consulta o guarda la entidad.

#### Arquitectura en capas

El backend se organiza en responsabilidades:

```text
Controlador HTTP
    -> Servicio
        -> Repository
            -> PostgreSQL
```

- Controller: recibe solicitudes HTTP y devuelve JSON.
- Service: aplica reglas de negocio.
- Repository: realiza el acceso a datos.
- Model/Entity: representa el dominio y se convierte en tablas.
- Config: contiene seguridad y CORS.
- DTO o parámetros internos: permiten transportar datos de entrada y salida.

Ejemplo:

```text
GET /api/servicios
-> ServicioController.listar()
-> ServicioService.listar()
-> ServicioRepository.findAllByOrderByIdAsc()
-> PostgreSQL
```

React nunca toca la base de datos. Dentro del backend hay una excepción que reconocemos: `ProductoController`, `ListaComprasController` y `AuthController` usan repositorios directamente en algunas operaciones.

#### Monolito modular

El backend es una sola aplicación Spring Boot desplegada como un JAR dentro de una imagen Docker. Sus módulos están separados por dominios:

```text
backend/src/main/java/com/marynails/
├── auth/       autenticación y usuarios
├── agenda/     citas, clientas y sectores
├── catalogo/   productos y movimientos
├── compras/    lista de compras
├── finanzas/   compras, gastos y resumen
├── config/     seguridad y CORS
├── model/      entidades comunes
├── service/    lógica compartida
├── repository/ acceso a datos
└── controller/ endpoints compartidos
```

El sistema tiene una unidad de despliegue y una única base de datos PostgreSQL. Por eso es un monolito modular, no una colección de microservicios.

### 2. Diagrama real de carpetas y capas

```text
marynails/
├── frontend/
│   ├── src/
│   │   ├── App.jsx
│   │   ├── api.js
│   │   └── components/
│   │       ├── Login.jsx
│   │       ├── Inicio.jsx
│   │       ├── Agenda.jsx
│   │       ├── Clientas.jsx
│   │       ├── Servicios.jsx
│   │       ├── Catalogo.jsx
│   │       ├── Compras.jsx
│   │       └── Finanzas.jsx
│   └── package.json
│
├── backend/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/
│       ├── java/com/marynails/
│       │   ├── MaryNailsApplication.java
│       │   ├── auth/
│       │   ├── agenda/
│       │   ├── catalogo/
│       │   ├── compras/
│       │   ├── finanzas/
│       │   ├── config/
│       │   ├── exception/
│       │   └── controller/, service/, repository/, model/
│       └── resources/
│           ├── application.properties
│           └── db/migration/
│
├── database/
├── docs/
└── .github/workflows/
```

### 3. Por qué un monolito, según los atributos de la clase 3

Elegimos un monolito modular porque necesitamos operar algo sencillo y seguro, y aceptamos que todo se despliega y escala junto.

- **Seguridad:** hay una sola puerta de entrada y los permisos se configuran en un solo lugar. El costo es que un fallo ahí afecta todo.
- **Disponibilidad:** solo hay un backend que vigilar. Pero si se cae, se cae completo. Además, el plan gratis de Render lo duerme cuando no se usa.
- **Rendimiento:** los módulos no se llaman por la red. A cambio, comparten memoria y procesador.
- **Lo que sacrificamos:** escalar cada módulo por separado. Hoy no lo necesitamos.

| Decisión | Alternativa | Justificación | Costo aceptado |
|---|---|---|---|
| Cliente-servidor con API REST | Vistas generadas en el servidor | Las reglas y los datos quedan centralizados | Coordinar HTTP, CORS y versiones |
| Backend en capas | Toda la lógica en controladores | Las reglas se prueban mejor | Más clases |
| Módulos dentro de un monolito | Microservicios | Menos infraestructura y transacciones más simples | Fallos y escalado compartidos |
| PostgreSQL con Flyway | Esquema manejado a mano | Los cambios se pueden repetir | Cuidar el orden de los scripts |

### 4. Patrones que aparecen dentro del monolito

- MVC dentro de la aplicación web: React coordina la navegación y los datos visuales; Spring controla recursos y servicios.
- Repositorio: `JpaRepository` separa el acceso a la persistencia.
- Inyección de dependencias: Spring entrega los servicios y repositorios en los constructores.
- Adaptadores externos no están implementados todavía para mensajería o proveedores de pago.
- API Gateway no es necesario con una sola API.

### 5. Tarea candidata para eventos

Una tarea adecuada sería enviar recordatorios de citas próximas.

Evento propuesto:

```text
CitaCreada
  -> registro de la cita
  -> publicación del evento
  -> consumidor de recordatorios
  -> correo o mensaje externo
```

Elegimos eventos para los recordatorios porque necesitamos desacoplar la creación de la cita de tareas externas y aceptamos que el envío sea asíncrono y requiera reintentos e idempotencia.

Todavía no está hecho. La idea es que Spring publique el evento y que un consumidor, con una cola o un proveedor externo, haga el envío después. Así guardar la cita no depende del mensaje.

---

---

## Taller aplicativo 5: Aplicaciones web y móviles

### 1. ¿MPA o SPA?

Mary Nails es una **SPA**. El navegador carga la aplicación una vez y React cambia las pantallas. Los datos llegan de la API en JSON.

Nos sirve porque Mary salta mucho entre agenda, clientas y compras. No queremos que todo se recargue cada vez.

También tiene un costo. Las pantallas se cambian con un estado de React, sin una dirección propia para cada una. Por eso no se puede compartir un enlace a la agenda, y el botón de atrás no regresa entre pestañas.

### 2. El camino móvil

Seguimos el árbol de decisión de la clase:

1. **¿Necesitamos funciones especiales del celular, como sensores o Bluetooth?** No. WhatsApp se abre con un enlace.
2. **¿Es obligatorio estar en una tienda de aplicaciones?** No. La usan Mary y Sharith.
3. **Resultado:** web adaptable y **PWA**.

La aplicación se puede instalar en el celular. Tiene manifiesto y *service worker*. Ojo: no funciona sin internet. Si no hay conexión al abrirla, muestra un aviso. No guarda datos en caché, para no enseñar información vieja.

Descartamos nativa y multiplataforma. Pedían más código y mantenimiento para algo que la web ya resuelve.

Elegimos una PWA porque necesitamos usarla en celular y computador, y aceptamos depender de internet.

### 3. Diagrama

Según la documentación de despliegue, queda así:

```mermaid
flowchart LR
    U["Mary y Sharith<br/>celular o computador"] --> F["Frontend SPA / PWA<br/>React + Vite<br/>Cloudflare Pages"]
    F -->|"HTTPS, JSON y token JWT"| B["API REST<br/>Spring Boot, Java 21<br/>Docker en Render"]
    B -->|"JPA / Hibernate"| D[("PostgreSQL<br/>Supabase")]
    F -.->|"enlace wa.me"| W["WhatsApp"]
```

Elegimos separar frontend y backend porque necesitamos una interfaz ágil y reglas en un solo lugar, y aceptamos coordinar dos despliegues.

### 4. Tres cosas que el backend no debe asumir

1. **Que quien llama tiene permiso.** Esconder un botón no protege nada. La API revisa la sesión y el rol.
2. **Que los valores enviados son correctos.** Un pago o un precio se deben validar en el servidor. Aquí tenemos un pendiente: todavía se acepta un pago mayor que el valor de la cita.
3. **Que solo existe nuestra pantalla.** Alguien puede llamar la API con Postman. Las reglas de fechas, horas y cupos deben cumplirse igual. También falta reforzar algunas.
