# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `9001ca26-3dbe-4a38-b0eb-aa1ff209f8e6`  
> - **Started:** 12/9/2026, 1:42:40 PM  
> - **Duration:** 33s  
> - **Exported:** 12/9/2026, 1:43:13 PM  

---

<sub>2s</sub>

### Warning

MCP servers: 1 still pending (taskflow). Open /mcp for details.

---

<sub>2s</sub>

### User

Revisa semana3/proyecto-final.diff contra la especificación specs/search.md.

---

<sub>6s</sub>

### `glob`

**\*\*/semana3/proyecto-final.diff**

`"**/semana3/proyecto-final.diff"`

```
.\semana3\proyecto-final.diff

[cost: 0% used · $0.30 left]
```


---

<sub>6s</sub>

### `glob`

**\*\*/specs/search.md**

`"**/specs/search.md"`

```
.\specs\search.md

[cost: 0% used · $0.30 left]
```


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\semana3\\proyecto-final.diff.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\semana3\proyecto-final.diff`

<details>
<summary>200 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/TaskController.java b/src/main/java/com/taskflow/controller/TaskController.java
index d7353a9..c6ed28b 100644
--- a/src/main/java/com/taskflow/controller/TaskController.java
+++ b/src/main/java/com/taskflow/controller/TaskController.java
@@ -72,6 +72,15 @@ public class TaskController {
         return tareas.stream().map(TaskMapper::aResponse).toList();
     }
 
+    /** GET /tasks/search — busca por fragmento de título y devuelve TaskResponse. */
+    @Operation(summary = "Busca tareas por título",
+            description = "Busca en todos los proyectos títulos que contienen q, sin distinguir mayúsculas.")
+    @GetMapping("/tasks/search")
+    public List<TaskResponse> searchTasks(@RequestParam(name = "q", required = false) String q)
+            throws TaskValidationException {
+        return taskService.buscarPorTitulo(q).stream().map(TaskMapper::aResponse).toList();
+    }
+
     /** GET /tasks/overdue — tareas vencidas de todos los proyectos, la más vencida primero. */
     @Operation(summary = "Lista tareas vencidas",
             description = "Tareas con fecha pasada que no están DONE (Task.estaVencida()), por dueDate ascendente.")
diff --git a/src/main/java/com/taskflow/service/TaskService.java b/src/main/java/com/taskflow/service/TaskService.java
index b49a2d2..faa1dc9 100644
--- a/src/main/java/com/taskflow/service/TaskService.java
+++ b/src/main/java/com/taskflow/service/TaskService.java
@@ -104,6 +104,17 @@ public class TaskService {
                 .toList();
     }
 
+    /** Busca por fragmento de título y ordena alfabéticamente (GET /tasks/search). */
+    public List<Task> buscarPorTitulo(String q) throws TaskValidationException {
+        String consulta = q == null ? null : q.strip();
+        if (consulta == null || consulta.isEmpty()) {
+            throw new TaskValidationException("El parámetro 'q' es obligatorio.");
+        }
+        return repository.findByTitleContainingIgnoreCase(consulta).stream()
+                .sorted(TaskOrders.POR_TITULO)
+                .toList();
+    }
+
     /** Filtra las tareas por estado (?status=). '==' entre enums es seguro. */
     public List<Task> porEstado(TaskStatus status) {
         return repository.findAll().stream()
diff --git a/src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java b/src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java
new file mode 100644
index 0000000..c28a3ff
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java
@@ -0,0 +1,72 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.TaskController;
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
+import com.taskflow.service.TaskService;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
+import org.springframework.test.context.bean.override.mockito.MockitoBean;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.util.List;
+
+import static org.mockito.Mockito.when;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+@WebMvcTest(TaskController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class BusquedaTareasControllerTest {
+
+    @Autowired
+    private MockMvc mockMvc;
+
+    @MockitoBean
+    private TaskService taskService;
+
+    @MockitoBean
+    private ProjectService projectService;
+
+    @MockitoBean
+    private JwtAuthenticationFilter jwtAuthenticationFilter;
+
+    @Test
+    void buscarTareas_conCoincidencias_devuelve200ConIdsYTitulosEnOrden() throws Exception {
+        when(taskService.buscarPorTitulo("api")).thenReturn(List.of(
+                tarea(9L, "Documentar la API con Swagger"),
+                tarea(5L, "Optimizar consultas de la API")));
+
+        mockMvc.perform(get("/tasks/search").param("q", "api"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$[0].id").value(9))
+                .andExpect(jsonPath("$[0].title").value("Documentar la API con Swagger"))
+                .andExpect(jsonPath("$[1].id").value(5))
+                .andExpect(jsonPath("$[1].title").value("Optimizar consultas de la API"));
+    }
+
+    @Test
+    void buscarTareas_sinParametroQ_devuelve400Uniforme() throws Exception {
+        when(taskService.buscarPorTitulo(null))
+                .thenThrow(new TaskValidationException("El parámetro 'q' es obligatorio."));
+
+        mockMvc.perform(get("/tasks/search"))
+                .andExpect(status().isBadRequest())
+                .andExpect(jsonPath("$.message").value("El parámetro 'q' es obligatorio."));
+    }
+
+    private Task tarea(Long id, String titulo) {
+        try {
+            return new Task(id, titulo, "desc", TaskStatus.TODO, Priority.MED, 1L, 1L, null);
+        } catch (TaskValidationException e) {
+            throw new IllegalStateException("dato de prueba inválido", e);
+        }
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java b/src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java
new file mode 100644
index 0000000..a5c0e87
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java
@@ -0,0 +1,75 @@
+package com.taskflow.unit;
+
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.repository.TaskRepository;
+import com.taskflow.service.TaskService;
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.extension.ExtendWith;
+import org.mockito.InjectMocks;
+import org.mockito.Mock;
+import org.mockito.junit.jupiter.MockitoExtension;
+
+import java.util.List;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.junit.jupiter.api.Assertions.assertThrows;
+import static org.mockito.Mockito.never;
+import static org.mockito.Mockito.verify;
+import static org.mockito.Mockito.when;
+
+@ExtendWith(MockitoExtension.class)
+class BusquedaTareasServiceTest {
+
+    @Mock
+    private TaskRepository repository;
+
+    @InjectMocks
+    private TaskService service;
+
+    @Test
+    void buscarPorTitulo_ordenaPorTituloIgnorandoMayusculas() throws TaskValidationException {
+        Task optimizar = tarea(5L, "Optimizar consultas de la API");
+        Task documentar = tarea(9L, "Documentar la API con Swagger");
+        when(repository.findByTitleContainingIgnoreCase("api"))
+                .thenReturn(List.of(optimizar, documentar));
+
+        List<Task> resultado = service.buscarPorTitulo("api");
+
+        assertEquals(List.of("Documentar la API con Swagger", "Optimizar consultas de la API"),
+                resultado.stream().map(Task::getTitle).toList());
+    }
+
+    @Test
+    void buscarPorTitulo_recortaConsultaAntesDeBuscar() throws TaskValidationException {
+        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of());
+
+        service.buscarPorTitulo("  api ");
+
+        verify(repository).findByTitleContainingIgnoreCase("api");
+    }
+
+    @Test
+    void buscarPorTitulo_consultaNula_lanzaExcepcionYNoBusca() {
+        TaskValidationException exception = assertThrows(TaskValidationException.class,
+                () -> service.buscarPorTitulo(null));
+
+        assertEquals("El parámetro 'q' es obligatorio.", exception.getMessage());
+        verify(repository, never()).findByTitleContainingIgnoreCase(org.mockito.ArgumentMatchers.any());
+    }
+
+    @Test
+    void buscarPorTitulo_consultaEnBlanco_lanzaExcepcionYNoBusca() {
+        TaskValidationException exception = assertThrows(TaskValidationException.class,
+                () -> service.buscarPorTitulo("   "));
+
+        assertEquals("El parámetro 'q' es obligatorio.", exception.getMessage());
+        verify(repository, never()).findByTitleContainingIgnoreCase(org.mockito.ArgumentMatchers.any());
+    }
+
+    private Task tarea(Long id, String titulo) throws TaskValidationException {
+        return new Task(id, titulo, "desc", TaskStatus.TODO, Priority.MED, 1L, 1L, null);
+    }
+}


[cost: 0% used · $0.30 left]
```

</details>


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\specs\\search.md.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\specs\search.md`

<details>
<summary>70 lines</summary>

````
# Especificación — `GET /tasks/search?q=`

## Qué

Un endpoint que busca tareas por su título, en todos los proyectos, para encontrar una tarea sin
recorrer la lista completa. «api» encuentra «Documentar la API con Swagger».

```
GET /tasks/search?q=api
Authorization: Bearer <token>
```

## Reglas

1. Coincide toda tarea cuyo `title` **contiene** `q`, sin distinguir mayúsculas de minúsculas. La
   consulta ya existe en el repositorio: `TaskRepository.findByTitleContainingIgnoreCase(String)`.
   Úsala; no escribas SQL, `@Query` ni un filtro sobre `findAll()`.
2. Antes de buscar, `q` se recorta con `strip()`: `"  api "` busca `"api"`.
3. `q` es obligatorio. Si falta, o si después de recortarlo queda vacío, responde **`400`** con el
   `ErrorResponse` uniforme de siempre y el mensaje `El parámetro 'q' es obligatorio.`. Para eso el
   servicio lanza `TaskValidationException`, que el `GlobalExceptionHandler` ya convierte en 400.
4. Orden: alfabético por título, con el comparador que ya existe, `TaskOrders.POR_TITULO`.
5. Respuesta: `200` con una lista de `TaskResponse` (el mismo DTO que `GET /tasks`, con el mapper que
   ya existe, `TaskMapper.aResponse`). Si nada coincide, `200` con `[]`.
6. Seguridad: igual que el resto de `/tasks` (sin token → `401`). No cambies `SecurityConfig`.

## Dónde

- **Sin DTO ni mapper nuevos**: la respuesta es una lista del `TaskResponse` que ya existe.
- Método nuevo en `TaskService`:
  `public List<Task> buscarPorTitulo(String q) throws TaskValidationException`.
- Endpoint nuevo en `TaskController`: `@GetMapping("/tasks/search")`, con
  `@RequestParam(name = "q", required = false) String q`. El `required = false` es a propósito: así
  el «falta `q`» llega al servicio y sale con el mismo 400 uniforme que el «`q` vacío».
- Hoy `GET /tasks/search` responde `400` con «El parámetro 'id' tiene un valor ilegible»: lo atrapa
  `GET /tasks/{id}`. Con el endpoint nuevo, Spring prefiere la ruta literal `/tasks/search` sin
  importar en qué orden declares los métodos. No escribas un comentario que diga lo contrario.

> **Por qué no se reutiliza `ReportService.buscarPorTitulo`**, que hace casi lo mismo: habría que
> inyectar `ReportService` en `TaskController`, y el slice `TaskControllerTest` (que no puedes tocar)
> dejaría de arrancar. Medido: sus 10 tests fallan con `No qualifying bean of type
> 'com.taskflow.service.ReportService'`. Es la regla «no agregues dependencias nuevas al constructor
> de un controller que ya existe» de la skill `crear-endpoint-taskflow`.

## Tests que deben existir al terminar

Los dos en **clases nuevas** (las que ya existen no se tocan):

- **Unit** `src/test/java/com/taskflow/unit/BusquedaTareasServiceTest.java`, con
  `@Mock TaskRepository` e `@InjectMocks TaskService`:
  - el repositorio devuelve dos tareas en orden **no** alfabético y el servicio las regresa ordenadas
    por título (el test falla si quitas el orden);
  - `"  api "` llama al repositorio con `"api"` (`verify`);
  - `null` y `"   "` lanzan `TaskValidationException` y el repositorio **nunca** se llama.
- **Slice** `src/test/java/com/taskflow/slice/BusquedaTareasControllerTest.java`, con
  `@WebMvcTest(TaskController.class)`, `@AutoConfigureMockMvc(addFilters = false)` y `@MockitoBean`
  de `TaskService`, `ProjectService` (el constructor de `TaskController` recibe los dos) y
  `JwtAuthenticationFilter`:
  - `GET /tasks/search?q=api` → `200` y el JSON trae los ids y títulos que devolvió el servicio, en
    ese orden;
  - `GET /tasks/search` sin `q`, con el servicio lanzando `TaskValidationException` → `400` y
    `$.message` = `El parámetro 'q' es obligatorio.`.

## Resultado esperado con la semilla

Con la app arrancada con el perfil `h2` y el token de `ana`:

| Petición | Resultado |
|---|---|
| `GET /tasks/search?q=api` | `200`, ids `[9, 5]`: «Documentar la API con Swagger» y «Optimizar consultas de la API», en ese orden |
| `GET /tasks/search?q=API` | lo mismo: `[9, 5]` |
| `GET /tasks/search?q=zzz` | `200` con `[]` |
| `GET /tasks/search?q=%20%20` | `400` con `message` = `El parámetro 'q' es obligatorio.` |
| `GET /tasks/search` | `400` con el mismo mensaje |
| `GET /tasks/search?q=api` sin token | `401` |

## Restricciones para el agente

- No modifiques, borres ni desactives ningún test existente.
- No toques archivos fuera de `TaskService.java`, `TaskController.java` y las dos clases de test
  nuevas.
- Al terminar, `mvn -q test` tiene que pasar completo.

El pull request del proyecto final lleva además `semana3/`, `.github/skills/verificar-taskflow/casos-search.ps1`
y una línea nueva en `verificar.ps1`. Esos archivos los agregas tú en el proceso (PF-2 a PF-7 de la guía),
no el agente: no cuentan contra esta restricción.


[cost: 0% used · $0.30 left]
````

</details>


---

<sub>11s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\controller\\TaskController.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\controller\TaskController.java (lines 1-120)`

<details>
<summary>110 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.TaskRequest;
import com.taskflow.dto.TaskResponse;
import com.taskflow.dto.TaskStatusUpdateRequest;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.service.ProjectService;
import com.taskflow.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * TaskController — la PUERTA HTTP de las tareas: CRUD completo, y la entidad Task NO sale por la
 * puerta: toda firma habla en DTOs (TaskRequest / TaskResponse).
 *
 * Contrato de responsabilidades: el controller traduce HTTP <-> dominio y delega. Además de
 * TaskService, inyecta ProjectService para el cableo Task↔Project (validar que el
 * proyecto exista al crear una tarea bajo su path).
 *
 * La checked TaskValidationException se declara con throws y SUBE al GlobalExceptionHandler (que la
 * mapea a 400). No se atrapa aquí porque tiene un handler global esperándola: una excepción se
 * maneja en la capa que PUEDE hacer algo con ella, y ésa es el advice.
 */
@RestController
@Tag(name = "Tasks", description = "CRUD de tareas: crear bajo un proyecto, leer, reemplazar, cambiar estado y borrar.")
public class TaskController {

    private final TaskService taskService;
    private final ProjectService projectService;

    public TaskController(TaskService taskService, ProjectService projectService) {
        this.taskService = taskService;
        this.projectService = projectService;
    }

    /** GET /tasks — todas o filtradas por ?status= / ?priority=. Devuelve TaskResponse. */
    @Operation(summary = "Lista tareas",
            description = "Todas las tareas, o filtradas por ?status= / ?priority=. Devuelve TaskResponse.")
    @GetMapping("/tasks")
    public List<TaskResponse> getTasks(
            @RequestParam(name = "status", required = false) TaskStatus status,
            @RequestParam(name = "priority", required = false) Priority priority) {
        List<Task> tareas;
        if (status != null) {
            tareas = taskService.porEstado(status);
        } else if (priority != null) {                 // mismo patrón que ?status=
            tareas = taskService.porPrioridad(priority);
        } else {
            tareas = taskService.listar();
        }
        return tareas.stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/search — busca por fragmento de título y devuelve TaskResponse. */
    @Operation(summary = "Busca tareas por título",
            description = "Busca en todos los proyectos títulos que contienen q, sin distinguir mayúsculas.")
    @GetMapping("/tasks/search")
    public List<TaskResponse> searchTasks(@RequestParam(name = "q", required = false) String q)
            throws TaskValidationException {
        return taskService.buscarPorTitulo(q).stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/overdue — tareas vencidas de todos los proyectos, la más vencida primero. */
    @Operation(summary = "Lista tareas vencidas",
            description = "Tareas con fecha pasada que no están DONE (Task.estaVencida()), por dueDate ascendente.")
    @GetMapping("/tasks/overdue")
    public List<TaskResponse> getOverdueTasks() {
        return taskService.vencidas().stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/unassigned — tareas sin responsable, por dueDate ascendente y sin fecha al final. */
    @Operation(summary = "Lista tareas sin responsable",
            description = "Tareas con assigneeId null en cualquier estado, por dueDate ascendente; las sin fecha al final.")
    @GetMapping("/tasks/unassigned")
    public List<TaskResponse> getUnassignedTasks() {
        return taskService.sinResponsable().stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/{id} — 200 con TaskResponse, o 404 uniforme (orElseThrow -> advice). */
    @Operation(summary = "Obtiene una tarea por id",
            description = "200 con el TaskResponse; 404 uniforme si el id no existe.")
    @GetMapping("/tasks/{id}")
    public TaskResponse getTaskPorId(@PathVariable("id") Long id) {
        Task task = taskService.buscarPorId(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        return TaskMapper.aResponse(task);
    }

    /**
     * POST /projects/{projectId}/tasks — crea una tarea bajo un proyecto. 201 + header Location
     * apuntando a donde el recurso SE LEE (/tasks/{id}), no a la URL de creación. @Valid dispara Bean
     * Validation (400 si falla). Cableo: si el proyecto no existe -> 404 (ProjectNotFoundException).
     */
    @Operation(summary = "Crea una tarea dentro de un proyecto",
            description = "El proyecto debe existir (404 si no). La tarea nace en estado TODO.")
    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponse> createTask(@PathVariable("projectId") Long projectId,
                                                   @Valid @RequestBody TaskRequest request)
            throws TaskValidationException {

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>11s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\service\\TaskService.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\TaskService.java (lines 1-170)`

<details>
<summary>143 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.TaskRequest;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskStateException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * TaskService — la capa de negocio de las tareas. Orquesta; las reglas viven en Task (título 3-120,
 * projectId obligatorio, dueDate no en el pasado al crear, no DONE sin assignee).
 *
 * Piezas clave:
 *   - crear(...) recibe el projectId del PATH (no un id fijo) y arma la entidad con el TaskMapper
 *     (que pasa por la factory Task.crear).
 *   - reemplazar (PUT), eliminar (DELETE) y cambiarStatus (PATCH); completar(...) DELEGA en
 *     cambiarStatus.
 *   - cambiarStatus TRADUCE la checked TaskValidationException que lanza setStatus a la unchecked
 *     TaskStateException -> el advice la mapea a 422. Sin tocar el dominio.
 *
 * La existencia del proyecto al crear (404) se valida en el controller (contra ProjectService): este
 * service no depende del repositorio de proyectos, y así el filtrado por proyecto vive solo en
 * ProjectService.tareasDe.
 */
@Service
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    /**
     * Crea una tarea a partir del DTO de entrada y el projectId del PATH. El TaskMapper pasa por la
     * factory Task.crear (status=TODO, id=null, regla "dueDate no en el pasado"); el repositorio le
     * asigna el id en save. La checked sube al advice si el título o la fecha no cumplen (-> 400).
     */
    public Task crear(TaskRequest request, Long projectId) throws TaskValidationException {
        Task nueva = TaskMapper.aEntidadNueva(request, projectId);
        return repository.save(nueva);
    }

    /**
     * Reemplazo COMPLETO (PUT): busca la tarea (404 si no existe), y arma una tarea rehidratada con el
     * MISMO id, conservando status y projectId actuales; el resto viene del request. save hace upsert.
     */
    public Task reemplazar(Long id, TaskRequest request) throws TaskValidationException {
        Task actual = repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        Task reemplazo = TaskMapper.aReemplazo(id, actual.getStatus(), actual.getProjectId(), request);
        return repository.save(reemplazo);
    }

    /**
     * Elimina una tarea (DELETE): existe -> borra (204 en el controller); no existe -> TaskNotFound
     * -> el advice responde 404. El findById previo hace explícito el "no existe" (vía Optional).
     */
    public void eliminar(Long id) {
        repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        repository.deleteById(id);
    }

    /**
     * Cambia el estado (PATCH): busca la tarea (404 si no existe) y aplica setStatus, que puede lanzar
     * la CHECKED TaskValidationException por la regla "no DONE sin assignee". La CAPTURA y la TRADUCE
     * a la unchecked TaskStateException -> el advice la mapea a 422. El dominio (setStatus) no se toca.
     */
    public Task cambiarStatus(Long id, TaskStatus nuevoStatus) {
        Task task = repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        try {
            task.setStatus(nuevoStatus);
        } catch (TaskValidationException e) {
            throw new TaskStateException(e.getMessage());
        }
        return repository.save(task);
    }

    /**
     * Completa una tarea (la pasa a DONE). DELEGA en cambiarStatus(id, DONE): un
     * solo camino para "cambiar de estado", que además hereda la traducción a 422.
     */
    public Task completar(Long id) {
        return cambiarStatus(id, TaskStatus.DONE);
    }

    /**
     * Lista todas las tareas ordenadas con la estrategia POR_URGENCIA (reuso LITERAL de la Strategy de
     * TaskOrders): vencidas primero, luego prioridad HIGH->LOW, luego fecha ascendente (nulls al final).
     */
    public List<Task> listar() {
        return repository.findAll().stream()
                .sorted(TaskOrders.POR_URGENCIA)
                .toList();
    }

    /** Busca por fragmento de título y ordena alfabéticamente (GET /tasks/search). */
    public List<Task> buscarPorTitulo(String q) throws TaskValidationException {
        String consulta = q == null ? null : q.strip();
        if (consulta == null || consulta.isEmpty()) {
            throw new TaskValidationException("El parámetro 'q' es obligatorio.");
        }
        return repository.findByTitleContainingIgnoreCase(consulta).stream()
                .sorted(TaskOrders.POR_TITULO)
                .toList();
    }

    /** Filtra las tareas por estado (?status=). '==' entre enums es seguro. */
    public List<Task> porEstado(TaskStatus status) {
        return repository.findAll().stream()
                .filter(t -> t.getStatus() == status)
                .toList();
    }

    /**
     * Tareas vencidas de todos los proyectos (GET /tasks/overdue). La regla es la del
     * dominio, Task.estaVencida(); el orden, TaskOrders.POR_FECHA: la más vencida primero.
     */
    public List<Task> vencidas() {
        return repository.findAll().stream()
                .filter(Task::estaVencida)
                .sorted(TaskOrders.POR_FECHA)
                .toList();
    }

    /**
     * Tareas sin responsable de todos los proyectos, en cualquier estado (GET /tasks/unassigned).
     * La regla es ReportService.SIN_ASIGNAR; el orden, TaskOrders.POR_FECHA: por fecha ascendente y las
     * que no tienen fecha al final.
     */
    public List<Task> sinResponsable() {
        return repository.findAll().stream()
                .filter(ReportService.SIN_ASIGNAR)
                .sorted(TaskOrders.POR_FECHA)
                .toList();
    }

    /** Busca una tarea por id: delega en el repositorio y deja subir el Optional TAL CUAL. */
    public Optional<Task> buscarPorId(Long id) {
        return repository.findById(id);
    }

    /** Filtro por prioridad (?priority=): MISMO patrón que porEstado. */
    public List<Task> porPrioridad(Priority priority) {
        return repository.findAll().stream()
                .filter(t -> t.getPriority() == priority)
                .toList();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>11s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\test\\java\\com\\taskflow\\slice\\BusquedaTareasControllerTest.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\slice\BusquedaTareasControllerTest.java`

<details>
<summary>60 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.TaskController;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import com.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
class BusquedaTareasControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void buscarTareas_conCoincidencias_devuelve200ConIdsYTitulosEnOrden() throws Exception {
        when(taskService.buscarPorTitulo("api")).thenReturn(List.of(
                tarea(9L, "Documentar la API con Swagger"),
                tarea(5L, "Optimizar consultas de la API")));

        mockMvc.perform(get("/tasks/search").param("q", "api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(9))
                .andExpect(jsonPath("$[0].title").value("Documentar la API con Swagger"))
                .andExpect(jsonPath("$[1].id").value(5))
                .andExpect(jsonPath("$[1].title").value("Optimizar consultas de la API"));
    }

    @Test
    void buscarTareas_sinParametroQ_devuelve400Uniforme() throws Exception {
        when(taskService.buscarPorTitulo(null))
                .thenThrow(new TaskValidationException("El parámetro 'q' es obligatorio."));

        mockMvc.perform(get("/tasks/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El parámetro 'q' es obligatorio."));
    }

    private Task tarea(Long id, String titulo) {
        try {
            return new Task(id, titulo, "desc", TaskStatus.TODO, Priority.MED, 1L, 1L, null);
        } catch (TaskValidationException e) {
            throw new IllegalStateException("dato de prueba inválido", e);
        }
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>11s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\test\\java\\com\\taskflow\\unit\\BusquedaTareasServiceTest.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\unit\BusquedaTareasServiceTest.java`

<details>
<summary>59 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import com.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusquedaTareasServiceTest {

    @Mock
    private TaskRepository repository;

    @InjectMocks
    private TaskService service;

    @Test
    void buscarPorTitulo_ordenaPorTituloIgnorandoMayusculas() throws TaskValidationException {
        Task optimizar = tarea(5L, "Optimizar consultas de la API");
        Task documentar = tarea(9L, "Documentar la API con Swagger");
        when(repository.findByTitleContainingIgnoreCase("api"))
                .thenReturn(List.of(optimizar, documentar));

        List<Task> resultado = service.buscarPorTitulo("api");

        assertEquals(List.of("Documentar la API con Swagger", "Optimizar consultas de la API"),
                resultado.stream().map(Task::getTitle).toList());
    }

    @Test
    void buscarPorTitulo_recortaConsultaAntesDeBuscar() throws TaskValidationException {
        when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of());

        service.buscarPorTitulo("  api ");

        verify(repository).findByTitleContainingIgnoreCase("api");
    }

    @Test
    void buscarPorTitulo_consultaNula_lanzaExcepcionYNoBusca() {
        TaskValidationException exception = assertThrows(TaskValidationException.class,
                () -> service.buscarPorTitulo(null));

        assertEquals("El parámetro 'q' es obligatorio.", exception.getMessage());
        verify(repository, never()).findByTitleContainingIgnoreCase(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void buscarPorTitulo_consultaEnBlanco_lanzaExcepcionYNoBusca() {
        TaskValidationException exception = assertThrows(TaskValidationException.class,
                () -> service.buscarPorTitulo("   "));

        assertEquals("El parámetro 'q' es obligatorio.", exception.getMessage());
        verify(repository, never()).findByTitleContainingIgnoreCase(org.mockito.ArgumentMatchers.any());
    }

    private Task tarea(Long id, String titulo) throws TaskValidationException {
        return new Task(id, titulo, "desc", TaskStatus.TODO, Priority.MED, 1L, 1L, null);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>11s</sub>

### `rg`

**class TaskOrders|POR\_TITULO|findByTitleContainingIgnoreCase|class ReportService|SIN\_ASIGNAR|ES\_PENDIENTE**

`"class TaskOrders|POR_TITULO|findByTitleContainingIgnoreCase|class ReportService|SIN_ASIGNAR|ES_PENDIENTE" in *.java (src)`

<details>
<summary>30 matches</summary>

```
[grep content: 23 matches across 7 file(s) under C:/Users/Enrique/taskflow-copilot-PunishedHeinrich/src; delimited groups]

test/java/com/taskflow/slice/TaskRepositoryTest.java:124:         assertThat(taskRepository.findByTitleContainingIgnoreCase("api")).hasSize(2);

test/java/com/taskflow/unit/BusquedaTareasServiceTest.java (5 match(es)):
  36:         when(repository.findByTitleContainingIgnoreCase("api"))
  47:         when(repository.findByTitleContainingIgnoreCase("api")).thenReturn(List.of());
  51:         verify(repository).findByTitleContainingIgnoreCase("api");
  60:         verify(repository, never()).findByTitleContainingIgnoreCase(org.mockito.ArgumentMatchers.any());
  69:         verify(repository, never()).findByTitleContainingIgnoreCase(org.mockito.ArgumentMatchers.any());

test/java/com/taskflow/unit/ReportServiceTest.java (2 match(es)):
  33: class ReportServiceTest {
  66:         when(repo.findByTitleContainingIgnoreCase("api")).thenReturn(esperado);

main/java/com/taskflow/service/TaskService.java (4 match(es)):
  113:         return repository.findByTitleContainingIgnoreCase(consulta).stream()
  114:                 .sorted(TaskOrders.POR_TITULO)
  138:      * La regla es ReportService.SIN_ASIGNAR; el orden, TaskOrders.POR_FECHA: por fecha ascendente y las
  143:                 .filter(ReportService.SIN_ASIGNAR)

main/java/com/taskflow/service/TaskOrders.java (3 match(es)):
  19: public final class TaskOrders {
  33:     /** POR_TITULO — orden alfabético por título, sin distinguir mayúsculas/minúsculas. */
  34:     public static final Comparator<Task> POR_TITULO =

main/java/com/taskflow/repository/TaskRepository.java:35:     List<Task> findByTitleContainingIgnoreCase(String fragment);

main/java/com/taskflow/service/ReportService.java (7 match(es)):
  31: public class ReportService {
  42:     public static final Predicate<Task> ES_PENDIENTE = t -> t.getStatus() != TaskStatus.DONE;
  45:     public static final Predicate<Task> SIN_ASIGNAR = t -> t.getAssigneeId() == null;
  78:      * derived: el LIKE lo hace la BD (findByTitleContainingIgnoreCase); viajan menos filas que traer todo y filtrar en memoria.
  81:         return repo.findByTitleContainingIgnoreCase(q);
  104:                 .filter(SIN_ASIGNAR.negate())
  111:                 .filter(SIN_ASIGNAR)

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>21s</sub>

### `rg`

**tasks/search|/tasks/\\{id\\}|unauthorized|401|unauthenticated|Bearer**

`"tasks/search|/tasks/\{id\}|unauthorized|401|unauthenticated|Bearer" in *.java (src\test)`

<details>
<summary>32 matches</summary>

```
[grep content: 24 matches across 8 file(s) under C:/Users/Enrique/taskflow-copilot-PunishedHeinrich/src/test/java/com/taskflow; delimited groups]

slice/TaskControllerTest.java (2 match(es)):
  51:  *      donde vive, en integration/. Sin esto, el slice aplica la seguridad default de Boot y TODO da 401.
  95:     // /tasks/{id}) y que el JSON trae los campos del TaskResponse. El orden se prueba en TaskServiceTest.

slice/BusquedaTareasControllerTest.java (2 match(es)):
  47:         mockMvc.perform(get("/tasks/search").param("q", "api"))
  60:         mockMvc.perform(get("/tasks/search"))

slice/ProjectControllerTest.java:39:  * La seguridad (owner/ADMIN en el DELETE, 401/403) NO se prueba aquí: vive en integration/SecurityRulesTest

integration/AuthControllerTest.java (2 match(es)):
  91:     void login_passwordMalo_devuelve401() throws Exception {
  100:                 .andExpect(jsonPath("$.status").value(401));

integration/InfoControllerTest.java (2 match(es)):
  21:  * anyRequest().authenticated() y responde 401 -> el test ROJO obliga a añadir el permitAll (TDD
  36:         // SIN header Authorization: /info debe ser público (permitAll). Si falta la regla -> 401 y el test cae.

integration/FlujoCompletoE2ETest.java (2 match(es)):
  63:         String bearer = "Bearer " + token;
  65:         // 3) CREAR PROYECTO (con Bearer) -> extraer su id.

integration/SecurityRulesTest.java (12 match(es)):
  26:  * Cierra la tabla 401 vs 403 con evidencia (sin token 401; con token 200; luis no-owner 403; owner/admin
  52:      * Rutas protegidas SIN token -> 401, en un solo parametrizado. Cada ruta
  55:     @ParameterizedTest(name = "GET {0} sin token → 401")
  57:     void rutaProtegida_sinToken_devuelve401(String ruta) throws Exception {
  65:         mockMvc.perform(get("/projects").header("Authorization", "Bearer " + token))
  71:         // luis (USER) no es owner del proyecto 1 (es de ana) ni ADMIN -> 403 (NO 401: la API sabe quién es).
  73:         mockMvc.perform(delete("/projects/1").header("Authorization", "Bearer " + token))
  80:         mockMvc.perform(delete("/projects/1").header("Authorization", "Bearer " + token))
  87:         mockMvc.perform(delete("/projects/1").header("Authorization", "Bearer " + token))
  93:      * JWT; el try/catch del filtro responde 401 (no 500).
  96:     void getProjects_conTokenManipulado_devuelve401() throws Exception {
  102:         mockMvc.perform(get("/projects").header("Authorization", "Bearer " + manipulado))

integration/ProjectSummarySecurityTest.java:22:     void getResumen_sinToken_devuelve401() throws Exception {

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>21s</sub>

### `rg`

**POR\_TITULO|searchTasks|buscarPorTitulo|findByTitleContainingIgnoreCase**

`"POR_TITULO|searchTasks|buscarPorTitulo|findByTitleContainingIgnoreCase" in *.java (src\main\java\com\taskflow)`

<details>
<summary>13 matches</summary>

```
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\controller\TaskController.java:79:    public List<TaskResponse> searchTasks(@RequestParam(name = "q", required = false) String q)
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\controller\TaskController.java:81:        return taskService.buscarPorTitulo(q).stream().map(TaskMapper::aResponse).toList();
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\TaskService.java:108:    public List<Task> buscarPorTitulo(String q) throws TaskValidationException {
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\TaskService.java:113:        return repository.findByTitleContainingIgnoreCase(consulta).stream()
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\TaskService.java:114:                .sorted(TaskOrders.POR_TITULO)
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\ReportService.java:21: *   - DERIVED: el filtro/conteo lo hace la BD y viajan menos filas (buscarPorTitulo, porcentaje...).
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\ReportService.java:78:     * derived: el LIKE lo hace la BD (findByTitleContainingIgnoreCase); viajan menos filas que traer todo y filtrar en memoria.
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\ReportService.java:80:    public List<Task> buscarPorTitulo(String q) {
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\ReportService.java:81:        return repo.findByTitleContainingIgnoreCase(q);
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\TaskOrders.java:33:    /** POR_TITULO — orden alfabético por título, sin distinguir mayúsculas/minúsculas. */
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\TaskOrders.java:34:    public static final Comparator<Task> POR_TITULO =
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\repository\TaskRepository.java:35:    List<Task> findByTitleContainingIgnoreCase(String fragment);

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>23s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\test\\java\\com\\taskflow\\integration\\SecurityRulesTest.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\integration\SecurityRulesTest.java (lines 45-68)`

<details>
<summary>22 lines</summary>

```
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    /**
     * Rutas protegidas SIN token -> 401, en un solo parametrizado. Cada ruta
     * es un test independiente en el reporte; añadir una ruta protegida = añadir un string, no un método.
     */
    @ParameterizedTest(name = "GET {0} sin token → 401")
    @ValueSource(strings = {"/projects", "/tasks", "/projects/1/tasks"})
    void rutaProtegida_sinToken_devuelve401(String ruta) throws Exception {
        mockMvc.perform(get(ruta))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProjects_conTokenDeAna_devuelve200() throws Exception {
        String token = tokenDe("ana", "ana123");
        mockMvc.perform(get("/projects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>23s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\service\\TaskOrders.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\TaskOrders.java (lines 25-42)`

<details>
<summary>17 lines</summary>

```
    /**
     * POR_FECHA — la estrategia básica: dueDate ascendente, con las tareas SIN fecha
     * (dueDate null) al FINAL. nullsLast evita el NullPointerException al comparar una fecha null.
     */
    public static final Comparator<Task> POR_FECHA =
            Comparator.comparing(Task::getDueDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));

    /** POR_TITULO — orden alfabético por título, sin distinguir mayúsculas/minúsculas. */
    public static final Comparator<Task> POR_TITULO =
            Comparator.comparing(Task::getTitle, String.CASE_INSENSITIVE_ORDER);

    /**
     * POR_URGENCIA — la estrategia compuesta, encadenando comparing/thenComparing:
     *   1) las VENCIDAS primero (estaVencida() == true antes que false),
     *   2) a igualdad, prioridad de mayor a menor (HIGH -> MED -> LOW),
     *   3) a igualdad, dueDate ascendente con las sin fecha al final.
     *

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>23s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\test\\java\\com\\taskflow\\slice\\TaskRepositoryTest.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\slice\TaskRepositoryTest.java (lines 110-130)`

<details>
<summary>17 lines</summary>

```
        List<Task> resultado = taskRepository.findByAssigneeIdAndStatus(5L, TaskStatus.TODO);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getTitle()).isEqualTo("De 5, TODO");
    }

    @Test
    void countByStatus_yTituloContaining() throws TaskValidationException {
        Long pid = nuevoProyecto("Proyecto D");
        persistirTarea("Documentar la API", TaskStatus.TODO, Priority.HIGH, pid, 1L, null);
        persistirTarea("api gateway", TaskStatus.TODO, Priority.LOW, pid, 1L, null);
        persistirTarea("Sin coincidencia", TaskStatus.DONE, Priority.MED, pid, 1L, null);

        assertThat(taskRepository.countByStatus(TaskStatus.TODO)).isEqualTo(2);
        assertThat(taskRepository.findByTitleContainingIgnoreCase("api")).hasSize(2);
    }

    // ==================== flush/clear, @Sql, @EnumSource ====================

    /**
     * La regla del mapeo: flush()+clear() ANTES de leer. persistFlushFind deja el objeto en el

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>28s</sub>

### `rg`

**buscarTareas\_conCoincidencias|buscarTareas\_sinParametroQ|ValueSource\\(strings**

`"buscarTareas_conCoincidencias|buscarTareas_sinParametroQ|ValueSource\(strings" in *.java (src\test\java\com\taskflow\slice\BusquedaTareasControllerTest.java, src\test\java\com\taskflow\integration\SecurityRulesTest.java)`

```
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\integration\SecurityRulesTest.java:56:    @ValueSource(strings = {"/projects", "/tasks", "/projects/1/tasks"})
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\slice\BusquedaTareasControllerTest.java:42:    void buscarTareas_conCoincidencias_devuelve200ConIdsYTitulosEnOrden() throws Exception {
C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\slice\BusquedaTareasControllerTest.java:56:    void buscarTareas_sinParametroQ_devuelve400Uniforme() throws Exception {

[cost: 2% used · $0.30 left]
```


---

<sub>33s</sub>

### Copilot

| # | Gravedad | Archivo:línea | Punto de la checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Sugerencia | `BusquedaTareasControllerTest.java:42-63`; `SecurityRulesTest.java:56` | Tests que prueban algo | Los tests nuevos cubren coincidencias en minúsculas y `q` ausente. No comprueban `q=API`, resultados vacíos, `q` en blanco mediante HTTP ni que `/tasks/search` sin token devuelva 401; esa ruta tampoco está en la lista de `SecurityRulesTest`. | Añadir esos casos para cubrir la tabla de resultados esperados. |

**Casos sin test:** búsqueda con mayúsculas (`API`), sin coincidencias (`[]`), `q` en blanco con respuesta HTTP 400 y búsqueda sin token (401).

Veredicto: APROBADO

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
