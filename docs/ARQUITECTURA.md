# Arquitectura de TaskFlow

Esta guía presenta las piezas principales de TaskFlow y sigue una petición real para que puedas
ubicar responsabilidades antes de modificar el código. La aplicación es una API REST con Spring
Boot, Java 21, Spring Security, JWT y persistencia JPA.

## Capas y paquetes

El código de producción está bajo `src/main/java/com/taskflow/`. El flujo habitual va del borde HTTP
hacia el dominio y la persistencia:

| Paquete | Responsabilidad |
|---|---|
| `controller` | Define las rutas HTTP, recibe DTOs, delega en los servicios y construye respuestas. Por ejemplo, `TaskController` y `ProjectController`. |
| `dto` | Contratos de entrada y salida de la API. Son records, como `TaskRequest` y `TaskResponse`; no se exponen entidades JPA directamente. |
| `service` | Coordina los casos de uso y la interacción entre componentes. `TaskService` trabaja con tareas y `ProjectService` con proyectos. |
| `mapper` | Convierte DTOs y entidades mediante mapeo manual. `TaskMapper` también dirige la creación a la factory de dominio. |
| `model` | Entidades y conceptos del dominio. `Task` contiene estado y reglas de negocio; `Project`, `User`, `TaskStatus`, `Priority` y `Role` representan los demás conceptos. |
| `repository` | Contratos de acceso a datos de Spring Data JPA, como `TaskRepository`, `ProjectRepository` y `UserRepository`. |
| `config` | Configuración de Spring y datos de desarrollo. `SecurityConfig` declara la cadena de filtros; `DataSeeder` prepara datos iniciales. |
| `security` | Validación de JWT y autorización asociada a recursos. Incluye `JwtAuthenticationFilter`, `JwtService` y `ProjectSecurity`. |
| `advice` y `exception` | Excepciones de la aplicación y su traducción a respuestas HTTP uniformes mediante `GlobalExceptionHandler`. |

La aplicación arranca en `TaskflowApiApplication`. `AuthController` y `AuthService` gestionan el
registro y el login; `JpaUserDetailsService` adapta los usuarios persistidos al contrato de Spring
Security. `ProjectMapper` cumple para proyectos el mismo papel que `TaskMapper` para tareas.

## Recorrido: `POST /projects/{projectId}/tasks`

1. **Entrada HTTP:** `TaskController.createTask` atiende la ruta. Spring deserializa el JSON en
   `TaskRequest` y `@Valid` aplica la validación de forma declarada en ese DTO: título no vacío, de
   3 a 120 caracteres, y prioridad obligatoria.
2. **Comprobación del proyecto:** el controlador consulta
   `ProjectService.buscarPorId(projectId)`. Si no existe, lanza `ProjectNotFoundException`; no se
   intenta crear la tarea.
3. **Caso de uso:** `TaskService.crear` recibe el DTO y el identificador tomado de la ruta. No confía
   en que el cliente elija el proyecto dentro del JSON.
4. **Conversión y reglas de creación:** `TaskMapper.aEntidadNueva` llama a `Task.crear`. La factory
   crea la entidad con estado inicial `TODO` e identificador aún nulo, y rechaza una fecha límite
   anterior a hoy.
5. **Persistencia:** `TaskService` llama a `TaskRepository.save`. El repositorio extiende
   `JpaRepository<Task, Long>`; Spring Data proporciona su implementación en tiempo de ejecución.
   JPA/Hibernate persiste `Task` en la tabla `tasks`, y la base de datos genera el identificador.
6. **Respuesta:** el controlador transforma la entidad guardada en `TaskResponse` con
   `TaskMapper.aResponse` y devuelve `201 Created`. La cabecera `Location` apunta a
   `/tasks/{id}`, la ruta desde la que se consulta el recurso.

Los errores siguen el mismo recorrido hacia el advice global: un fallo de `@Valid` o una regla de
creación produce `400`, y un proyecto inexistente produce `404`. `GlobalExceptionHandler` construye
el cuerpo uniforme `ErrorResponse`. La entidad nunca cruza el límite HTTP: la respuesta siempre se
forma con el DTO.

## Dónde viven las reglas de negocio

Las reglas que dependen del estado y los datos de una tarea pertenecen a `Task`, no al controlador:

- El título debe tener entre 3 y 120 caracteres y toda tarea debe tener `projectId`.
- `Task.crear` establece el estado inicial `TODO` y no permite una fecha límite pasada al crear.
- `Task.setStatus` impide pasar a `DONE` sin responsable (`assigneeId`).
- `Task.estaVencida` determina si una tarea con fecha ya pasada sigue sin terminar.

`TaskRequest` valida la forma del JSON en la frontera HTTP, mientras que `TaskService` coordina y
traduce errores cuando corresponde. Por ejemplo, al cambiar el estado, el servicio convierte
`TaskValidationException` en `TaskStateException`; `GlobalExceptionHandler` responde `422`.
La validación de la fecha es específica de la creación: la rehidratación de una tarea existente
puede conservar una fecha ya pasada.

## Seguridad con JWT

`SecurityConfig` configura una cadena sin sesión (`STATELESS`) e instala `JwtAuthenticationFilter`
antes del filtro de autenticación de usuario y contraseña. Las rutas `/auth/**`, `/info`, Swagger,
la consola H2 y los archivos de la interfaz estática son públicos; el resto requiere autenticación.
Por tanto, el endpoint de creación de tareas necesita un token válido, pero no define una
autorización adicional por rol.

El cliente obtiene el token en `POST /auth/login`. `AuthService.login` delega la comprobación de
credenciales en el `AuthenticationManager`, configurado con `JpaUserDetailsService` y BCrypt, y
`JwtService` firma un token con el nombre de usuario como sujeto y una fecha de expiración. El
cliente envía ese token en `Authorization: Bearer <token>` en las siguientes peticiones.

En cada petición, `JwtAuthenticationFilter` extrae y verifica el token mediante `JwtService`,
carga el usuario desde la base de datos y coloca su autenticación y roles en el contexto de Spring
Security. Un token inválido o expirado recibe `401`; sin token, las rutas protegidas también reciben
`401`. Un usuario autenticado sin permiso recibe `403`. La regla específica para borrar proyectos
la aplica `@PreAuthorize` junto con `ProjectSecurity`.

El filtro corre antes del controlador, por lo que `GlobalExceptionHandler` no procesa sus errores:
el propio filtro escribe el `401`. En cambio, los errores de negocio que se lanzan durante el
procesamiento MVC sí pasan por el advice.

## Organización de los tests

Los tests viven en `src/test/java/com/taskflow/` y se agrupan por nivel:

| Nivel | Qué aísla o comprueba | Ejemplos |
|---|---|---|
| `unit` | Lógica sin levantar Spring; JUnit y Mockito. | `TaskServiceTest` en `src/test/java/com/taskflow/unit/TaskServiceTest.java` y `TaskValidationTest` en `src/test/java/com/taskflow/unit/TaskValidationTest.java`. |
| `slice` | Una parte del contexto de Spring: MVC con `@WebMvcTest` o persistencia con `@DataJpaTest`. | `TaskControllerTest` en `src/test/java/com/taskflow/slice/TaskControllerTest.java` y `TaskRepositoryTest` en `src/test/java/com/taskflow/slice/TaskRepositoryTest.java`. |
| `integration` | El contexto completo con `@SpringBootTest` y perfil de test, incluyendo flujos y seguridad. | `FlujoCompletoE2ETest` en `src/test/java/com/taskflow/integration/FlujoCompletoE2ETest.java` y `SecurityRulesTest` en `src/test/java/com/taskflow/integration/SecurityRulesTest.java`. |

La ejecución habitual es `mvn test`. El test `TaskRepositoryPostgresIT`, en
`src/test/java/com/taskflow/integration/TaskRepositoryPostgresIT.java`, es la excepción: usa
Testcontainers para probar contra PostgreSQL real y no forma parte de la ejecución normal. Se activa
explícitamente con `mvn test -Ddocker.tests=true` y requiere Docker. Las dependencias y ese perfil
están definidos en `pom.xml`.
