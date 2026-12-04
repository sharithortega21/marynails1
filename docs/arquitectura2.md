# Mary Nails - Talleres de arquitectura

1 de diciembre de 2026

Proyecto: Mary Nails

Stack real del proyecto:

- Frontend: React 19, Vite 8 y JavaScript.
- Backend: Spring Boot 4.1.2, Java 21 y Maven.
- Persistencia: PostgreSQL, Spring Data JPA/Hibernate y Flyway.
- Seguridad: Spring Security, BCrypt y JWT.
- Despliegue observado: frontend en Cloudflare Pages y backend como contenedor Docker en Render.

---

## Taller aplicativo 1 - Clases 1 a 4: estilos y decisiones arquitectónicas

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

No se salta una capa desde el frontend: React no accede directamente a JPA ni a PostgreSQL.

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

### 3. Justificación de la decisión de despliegue

Elegimos monolito modular porque necesitamos reducir la operación de un equipo pequeño y aceptamos escalar y desplegar todos los módulos como una sola unidad.

| Decisión | Alternativa | Justificación | Costo aceptado |

| Decisión: Cliente-servidor con API REST  
Alternativa: Backend que genere todas las vistas o acceso directo del frontend a PostgreSQL  
Justificación: Centraliza autenticación, reglas y datos para que el frontend solo renderice operaciones 
Costo aceptado: Coordinación HTTP, CORS y versionado básico |

| Decisión: Backend en capas 
Alternativa: Controladores con toda la lógica 
Justificación: Hace comprobables las reglas y separa el acceso a datos 
Costo aceptado: Más clases e indirecta entre componentes |

| Decisión: Módulos por dominio dentro de un monolito 
Alternativa: Microservicios independientes 
Justificación: Reduce infraestructura y facilita transacciones locales y desarrollo para un equipo pequeño  
Costo aceptado: Menor aislamiento ante fallos y escalado conjunto |

|  Decisión: PostgreSQL con Flyway  
Alternativa: Esquema administrado manualmente 
Justificación: Garantiza integridad relacional y migraciones reproducibles 
Costo aceptado: Mantener scripts en orden y cuidar cambios del esquema |

Esta decisión favorece mantenibilidad, simplicidad operativa y consistencia en citas, inventario y finanzas. No se elige microservicios porque no existen cargas diferenciadas ni equipos autónomos que justifiquen actualmente redes, observabilidad distribuida y consistencia eventual.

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

No se implementa esta integración como servidor local dentro de la respuesta: Spring podría publicar el evento y un consumidor con cola o un proveedor externo se encargaría del envío posterior.

---

