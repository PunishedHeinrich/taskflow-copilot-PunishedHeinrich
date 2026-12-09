# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `4738f5f7-92ce-4c4c-8a52-059a964d434a`  
> - **Started:** 12/9/2026, 7:26:09 AM  
> - **Duration:** 31s  
> - **Exported:** 12/9/2026, 7:26:41 AM  

---

<sub>3s</sub>

### User

Revisa evidencia/dia4/summary.diff contra la especificación specs/summary.md.

---

<sub>6s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\evidencia\\dia4\\summary.diff.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\evidencia\dia4\summary.diff`

<details>
<summary>270 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/ProjectController.java b/src/main/java/com/taskflow/controller/ProjectController.java
index bef609e..ad0c5cd 100644
--- a/src/main/java/com/taskflow/controller/ProjectController.java
+++ b/src/main/java/com/taskflow/controller/ProjectController.java
@@ -2,6 +2,7 @@ package com.taskflow.controller;
 
 import com.taskflow.dto.ProjectRequest;
 import com.taskflow.dto.ProjectResponse;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.dto.TaskResponse;
 import com.taskflow.exception.ProjectNotFoundException;
 import com.taskflow.mapper.ProjectMapper;
@@ -86,6 +87,16 @@ public class ProjectController {
         return tareas.stream().map(TaskMapper::aResponse).toList();
     }
 
+    /** GET /projects/{id}/summary — resumen de tareas; 404 uniforme si el proyecto no existe. */
+    @Operation(summary = "Obtiene el resumen de tareas de un proyecto",
+            description = "Devuelve el total, el conteo por estado y las tareas vencidas. 404 si el proyecto no existe.")
+    @GetMapping("/projects/{id}/summary")
+    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
+        Project proyecto = projectService.buscarPorId(id)
+                .orElseThrow(() -> new ProjectNotFoundException(id));
+        return projectService.resumen(proyecto);
+    }
+
     /**
      * POST /projects — 201 + Location a /projects/{id}. @Valid dispara Bean Validation (400 si falla).
      * El owner sale del JWT — el Authentication (inyectado por Spring Security) trae el username
diff --git a/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
new file mode 100644
index 0000000..38c95ac
--- /dev/null
+++ b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
@@ -0,0 +1,14 @@
+package com.taskflow.dto;
+
+import com.taskflow.model.TaskStatus;
+
+import java.util.Map;
+
+public record ProjectSummaryResponse(
+        Long projectId,
+        String projectName,
+        long totalTasks,
+        Map<TaskStatus, Long> byStatus,
+        long overdue
+) {
+}
diff --git a/src/main/java/com/taskflow/mapper/ProjectMapper.java b/src/main/java/com/taskflow/mapper/ProjectMapper.java
index 38f44a0..bd959eb 100644
--- a/src/main/java/com/taskflow/mapper/ProjectMapper.java
+++ b/src/main/java/com/taskflow/mapper/ProjectMapper.java
@@ -1,7 +1,11 @@
 package com.taskflow.mapper;
 
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.dto.ProjectResponse;
 import com.taskflow.model.Project;
+import com.taskflow.model.TaskStatus;
+
+import java.util.Map;
 
 /**
  * ProjectMapper — puente DTO &lt;-&gt; dominio del lado Project. Estático, a mano, sin MapStruct.
@@ -21,4 +25,10 @@ public final class ProjectMapper {
         return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),
                 p.getOwnerId(), p.getCreatedAt());
     }
+
+    /** Mapea el resumen calculado del proyecto a su DTO de salida. */
+    public static ProjectSummaryResponse aResumen(Long projectId, String projectName, long totalTasks,
+                                                   Map<TaskStatus, Long> byStatus, long overdue) {
+        return new ProjectSummaryResponse(projectId, projectName, totalTasks, byStatus, overdue);
+    }
 }
diff --git a/src/main/java/com/taskflow/service/ProjectService.java b/src/main/java/com/taskflow/service/ProjectService.java
index b3e9d0f..39eac33 100644
--- a/src/main/java/com/taskflow/service/ProjectService.java
+++ b/src/main/java/com/taskflow/service/ProjectService.java
@@ -1,9 +1,12 @@
 package com.taskflow.service;
 
 import com.taskflow.dto.ProjectRequest;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.exception.ProjectNotFoundException;
+import com.taskflow.mapper.ProjectMapper;
 import com.taskflow.model.Project;
 import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
 import com.taskflow.model.User;
 import com.taskflow.repository.ProjectRepository;
 import com.taskflow.repository.TaskRepository;
@@ -12,7 +15,9 @@ import org.springframework.security.core.userdetails.UsernameNotFoundException;
 import org.springframework.stereotype.Service;
 
 import java.time.LocalDate;
+import java.util.EnumMap;
 import java.util.List;
+import java.util.Map;
 import java.util.Optional;
 
 /**
@@ -60,6 +65,20 @@ public class ProjectService {
         return taskRepository.findByProjectId(projectId);
     }
 
+    /** Resume el total de tareas, sus estados y cuántas están vencidas. */
+    public ProjectSummaryResponse resumen(Project proyecto) {
+        List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
+        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
+        for (TaskStatus estado : TaskStatus.values()) {
+            porEstado.put(estado, 0L);
+        }
+        tareas.forEach(tarea -> porEstado.merge(tarea.getStatus(), 1L, Long::sum));
+        long vencidas = tareas.stream().filter(Task::estaVencida).count();
+
+        return ProjectMapper.aResumen(proyecto.getId(), proyecto.getName(), tareas.size(),
+                porEstado, vencidas);
+    }
+
     /**
      * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
      * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
diff --git a/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
new file mode 100644
index 0000000..96454eb
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
@@ -0,0 +1,66 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.ProjectController;
+import com.taskflow.dto.ProjectSummaryResponse;
+import com.taskflow.model.Project;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
+import org.springframework.test.context.bean.override.mockito.MockitoBean;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.util.Map;
+import java.util.Optional;
+
+import static org.mockito.ArgumentMatchers.any;
+import static org.mockito.Mockito.when;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+@WebMvcTest(ProjectController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class ProjectSummaryControllerTest {
+
+    @Autowired
+    private MockMvc mockMvc;
+
+    @MockitoBean
+    private ProjectService projectService;
+
+    @MockitoBean
+    private JwtAuthenticationFilter jwtAuthenticationFilter;
+
+    @Test
+    void getResumen_proyectoExistente_devuelve200ConCadaCampo() throws Exception {
+        when(projectService.buscarPorId(2L))
+                .thenReturn(Optional.of(new Project(2L, "App Móvil", "d", 1L, null)));
+        when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
+                2L, "App Móvil", 4,
+                Map.of(TaskStatus.TODO, 1L, TaskStatus.IN_PROGRESS, 2L, TaskStatus.DONE, 1L),
+                1));
+
+        mockMvc.perform(get("/projects/2/summary"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$.projectId").value(2))
+                .andExpect(jsonPath("$.projectName").value("App Móvil"))
+                .andExpect(jsonPath("$.totalTasks").value(4))
+                .andExpect(jsonPath("$.byStatus.TODO").value(1))
+                .andExpect(jsonPath("$.byStatus.IN_PROGRESS").value(2))
+                .andExpect(jsonPath("$.byStatus.DONE").value(1))
+                .andExpect(jsonPath("$.overdue").value(1));
+    }
+
+    @Test
+    void getResumen_proyectoInexistente_devuelve404() throws Exception {
+        when(projectService.buscarPorId(99L)).thenReturn(Optional.empty());
+
+        mockMvc.perform(get("/projects/99/summary"))
+                .andExpect(status().isNotFound())
+                .andExpect(jsonPath("$.status").value(404));
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
new file mode 100644
index 0000000..2b354c9
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
@@ -0,0 +1,75 @@
+package com.taskflow.unit;
+
+import com.taskflow.dto.ProjectSummaryResponse;
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Project;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.repository.ProjectRepository;
+import com.taskflow.repository.TaskRepository;
+import com.taskflow.repository.UserRepository;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.extension.ExtendWith;
+import org.mockito.InjectMocks;
+import org.mockito.Mock;
+import org.mockito.junit.jupiter.MockitoExtension;
+
+import java.time.LocalDate;
+import java.util.EnumMap;
+import java.util.List;
+import java.util.Map;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.mockito.Mockito.when;
+
+@ExtendWith(MockitoExtension.class)
+class ProjectSummaryServiceTest {
+
+    @Mock
+    private ProjectRepository projectRepository;
+
+    @Mock
+    private TaskRepository taskRepository;
+
+    @Mock
+    private UserRepository userRepository;
+
+    @InjectMocks
+    private ProjectService service;
+
+    private final Project proyecto = new Project(2L, "App Móvil", "d", 1L, null);
+
+    @Test
+    void resumen_cuentaEstadosYVencidas() throws TaskValidationException {
+        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
+                tarea(1L, TaskStatus.TODO, LocalDate.now().minusDays(1)),
+                tarea(2L, TaskStatus.TODO, null),
+                tarea(3L, TaskStatus.IN_PROGRESS, null),
+                tarea(4L, TaskStatus.DONE, LocalDate.now().minusDays(1))));
+
+        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
+        porEstado.put(TaskStatus.TODO, 2L);
+        porEstado.put(TaskStatus.IN_PROGRESS, 1L);
+        porEstado.put(TaskStatus.DONE, 1L);
+        assertEquals(new ProjectSummaryResponse(2L, "App Móvil", 4, porEstado, 1),
+                service.resumen(proyecto));
+    }
+
+    @Test
+    void resumen_proyectoSinTareas_devuelveCerosYTodosLosEstados() {
+        when(taskRepository.findByProjectId(2L)).thenReturn(List.of());
+
+        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
+        porEstado.put(TaskStatus.TODO, 0L);
+        porEstado.put(TaskStatus.IN_PROGRESS, 0L);
+        porEstado.put(TaskStatus.DONE, 0L);
+        assertEquals(new ProjectSummaryResponse(2L, "App Móvil", 0, porEstado, 0),
+                service.resumen(proyecto));
+    }
+
+    private Task tarea(Long id, TaskStatus estado, LocalDate vencimiento) throws TaskValidationException {
+        return new Task(id, "Tarea " + id, "d", estado, Priority.MED, 2L, 1L, vencimiento);
+    }
+}


[cost: 0% used · $0.30 left]
```

</details>


---

<sub>6s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\specs\\summary.md.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\specs\summary.md`

<details>
<summary>53 lines</summary>

````
## Qué se pide

Un endpoint nuevo, `GET /projects/{id}/summary`, que resume un proyecto: **cuántas tareas tiene en
cada estado y cuántas están vencidas**. Sirve para pintar un tablero sin descargar todas las tareas del
proyecto. Pide el token de `POST /auth/login`, como todo lo que no es público.

## Respuesta 200

```json
{
  "projectId": 2,
  "projectName": "App Móvil",
  "totalTasks": 4,
  "byStatus": { "TODO": 1, "IN_PROGRESS": 2, "DONE": 1 },
  "overdue": 1
}
```

| Campo | Tipo | Qué es |
|---|---|---|
| `projectId` | número | el `id` del proyecto pedido |
| `projectName` | texto | el `name` del proyecto |
| `totalTasks` | número | cuántas tareas tiene el proyecto |
| `byStatus` | objeto | una clave por cada valor de `TaskStatus` (`TODO`, `IN_PROGRESS`, `DONE`), **siempre las tres**, aunque valgan 0 |
| `overdue` | número | cuántas tareas del proyecto cumplen `Task.estaVencida()` |

## Reglas

1. **Vencida** es exactamente lo que ya dice `Task.estaVencida()`: tiene fecha límite, la fecha ya pasó y
   el estado no es `DONE`. Se reutiliza ese método; no se reescribe la regla en el servicio.
2. Un proyecto **sin tareas** responde 200 con `totalTasks` 0, las tres claves de `byStatus` en 0 y `overdue` 0.
3. Un proyecto **que no existe** responde **404** con el `ErrorResponse` uniforme de siempre
   (`ProjectNotFoundException`, igual que `GET /projects/{id}`).
4. **Sin token** responde **401**, como todo lo que no es público.
5. Cualquier usuario autenticado puede pedir el resumen de cualquier proyecto (igual que `GET /projects/{id}/tasks`).

## Resultado esperado con la semilla del perfil `h2`

| Petición | `totalTasks` | `byStatus` | `overdue` |
|---|---|---|---|
| `GET /projects/1/summary` | 5 | `TODO` 3 · `IN_PROGRESS` 1 · `DONE` 1 | 0 (la tarea 2 tiene fecha pasada, pero está `DONE`) |
| `GET /projects/2/summary` | 4 | `TODO` 1 · `IN_PROGRESS` 2 · `DONE` 1 | 1 (la tarea 7) |
| `GET /projects/3/summary` | 0 | `TODO` 0 · `IN_PROGRESS` 0 · `DONE` 0 | 0 |
| `GET /projects/99/summary` | — | — | 404 |

Si antes de probar creaste tareas en un proyecto (por la UI o con el servidor MCP), `totalTasks` y
`TODO` de ese proyecto suben en la misma cantidad. Al reiniciar la app con el perfil `h2` vuelven a
ser los de la tabla.

## Cómo se construye (convenciones de TaskFlow)

- DTO de salida: un `record` en `com.taskflow.dto`, `ProjectSummaryResponse`.
- La lógica de conteo va en el servicio (`ProjectService`), no en el controller.
- El controller solo traduce HTTP: busca el proyecto (404 si no existe) y delega.
- Tests:
  - **unit** del servicio con Mockito: un proyecto con tareas en los tres estados y una vencida; un proyecto sin tareas.
  - **slice** `@WebMvcTest` del controller: 200 con el JSON de arriba y 404 con un proyecto inexistente.
- `mvn -q test` en verde al terminar, sin modificar tests existentes.

## Criterios de aceptación

- [ ] `GET /projects/2/summary` con el token de `ana` devuelve el JSON del ejemplo.
- [ ] `GET /projects/3/summary` devuelve ceros en los cinco números.
- [ ] `GET /projects/99/summary` devuelve 404.
- [ ] `mvn -q test` en verde: los tests de antes más los nuevos.


[cost: 0% used · $0.30 left]
````

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\controller\\ProjectController.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\controller\ProjectController.java`

<details>
<summary>134 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.dto.TaskResponse;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
 * ProjectController — la puerta HTTP de los proyectos: CRUD completo, en DTOs
 * (ProjectRequest / ProjectResponse); las tareas de un proyecto salen como TaskResponse.
 *
 * Repetición deliberada del patrón de TaskController: mismos gestos (201 + Location, @Valid, 404 vía
 * orElseThrow -> advice). Con el lado Project queda completa la tabla de endpoints de la API (menos /auth/*).
 */
@RestController
@Tag(name = "Projects", description = "CRUD de proyectos y sus tareas. Borrar un proyecto arrastra sus tareas (cascada).")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** GET /projects — todos los proyectos como ProjectResponse. */
    @Operation(summary = "Lista todos los proyectos",
            description = "Devuelve todos los proyectos como ProjectResponse (lista vacía si no hay ninguno).")
    @GetMapping("/projects")
    public List<ProjectResponse> getProjects() {
        return projectService.listar().stream()
                .map(ProjectMapper::aResponse)
                .toList();
    }

    /** GET /projects/{id} — 200 con ProjectResponse; 404 uniforme si no existe. */
    @Operation(summary = "Obtiene un proyecto por id",
            description = "200 con el ProjectResponse; 404 uniforme si el id no existe.")
    @GetMapping("/projects/{id}")
    public ProjectResponse getProject(@PathVariable("id") Long id) {
        Project proyecto = projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        return ProjectMapper.aResponse(proyecto);
    }

    /**
     * GET /projects/{id}/tasks — las tareas de un proyecto como TaskResponse. Distinción clave:
     * proyecto inexistente -> 404 (orElseThrow); proyecto sin tareas -> 200 con []. El filtro
     * ?status= es opcional (mismo enum que /tasks). Delega en ProjectService.tareasDe.
     */
    @Operation(summary = "Lista las tareas de un proyecto",
            description = "Tareas del proyecto como TaskResponse; 404 si el proyecto no existe, 200 con [] si no tiene tareas. Filtro opcional ?status=.")
    @GetMapping("/projects/{id}/tasks")
    public List<TaskResponse> getTareasDeProyecto(
            @PathVariable("id") Long id,
            @RequestParam(name = "status", required = false) TaskStatus status) {   // status: opcional
        projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        List<Task> tareas = projectService.tareasDe(id);
        if (status != null) {                          // filtro opcional por estado
            tareas = tareas.stream().filter(t -> t.getStatus() == status).toList();
        }
        return tareas.stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /projects/{id}/summary — resumen de tareas; 404 uniforme si el proyecto no existe. */
    @Operation(summary = "Obtiene el resumen de tareas de un proyecto",
            description = "Devuelve el total, el conteo por estado y las tareas vencidas. 404 si el proyecto no existe.")
    @GetMapping("/projects/{id}/summary")
    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
        Project proyecto = projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        return projectService.resumen(proyecto);
    }

    /**
     * POST /projects — 201 + Location a /projects/{id}. @Valid dispara Bean Validation (400 si falla).
     * El owner sale del JWT — el Authentication (inyectado por Spring Security) trae el username
     * del token; el service lo resuelve a ownerId. El dueño es QUIEN crea, no una constante.
     */
    @Operation(summary = "Crea un proyecto",
            description = "El owner se toma del usuario autenticado (el username del JWT).")
    @PostMapping("/projects")
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest request,
                                                         Authentication authentication) {
        Project creado = projectService.crear(request, authentication.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/projects/{id}")
                .buildAndExpand(creado.getId())
                .toUri();
        return ResponseEntity.created(location).body(ProjectMapper.aResponse(creado));
    }

    /** PUT /projects/{id} — reemplazo COMPLETO. 200 con ProjectResponse; 404 si no existe. */
    @Operation(summary = "Reemplaza un proyecto",
            description = "Conserva id, owner y createdAt; name y description vienen del cuerpo.")
    @PutMapping("/projects/{id}")
    public ProjectResponse updateProject(@PathVariable("id") Long id,
                                         @Valid @RequestBody ProjectRequest request) {
        Project actualizado = projectService.reemplazar(id, request);
        return ProjectMapper.aResponse(actualizado);
    }

    /**
     * DELETE /projects/{id} — 204 No Content; 404 si no existe. Borra en cascada las tareas del
     * proyecto (regla "no Task sin Project").
     *
     * La regla de negocio, aplicada: @PreAuthorize se evalúa ANTES del método: pasa si el
     * usuario es ADMIN o es el owner del proyecto (bean @projectSecurity, data-driven). Un USER que no
     * es owner -> 403 (la API SÍ sabe quién es, por eso 403 y no 401). Proyecto inexistente ->
     * esOwner devuelve true a propósito para que hable el 404 del servicio.
     */
    @Operation(summary = "Borra un proyecto y sus tareas",
            description = "Solo ADMIN o el owner. Un USER no-owner recibe 403.")
    @PreAuthorize("hasRole('ADMIN') or @projectSecurity.esOwner(#id, authentication.name)")
    @DeleteMapping("/projects/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable("id") Long id) {
        projectService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\dto\\ProjectSummaryResponse.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\dto\ProjectSummaryResponse.java`

<details>
<summary>12 lines</summary>

```
package com.taskflow.dto;

import com.taskflow.model.TaskStatus;

import java.util.Map;

public record ProjectSummaryResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        Map<TaskStatus, Long> byStatus,
        long overdue
) {
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\mapper\\ProjectMapper.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\mapper\ProjectMapper.java`

<details>
<summary>29 lines</summary>

```
package com.taskflow.mapper;

import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.dto.ProjectResponse;
import com.taskflow.model.Project;
import com.taskflow.model.TaskStatus;

import java.util.Map;

/**
 * ProjectMapper — puente DTO &lt;-&gt; dominio del lado Project. Estático, a mano, sin MapStruct.
 *
 * Mapeo trivial: la entidad guarda 'ownerId' directo (no un objeto User), así que aResponse no
 * deriva el id desde un objeto — lee p.getOwnerId() tal cual. Cuando el
 * dominio coincide con el contrato de salida (ProjectResponse con ownerId Long), el mapeo es una línea.
 */
public final class ProjectMapper {

    private ProjectMapper() {
        // no instanciable
    }

    /** Entidad -> DTO de salida. ownerId sale directo del campo (sin puente por objeto). */
    public static ProjectResponse aResponse(Project p) {
        return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),
                p.getOwnerId(), p.getCreatedAt());
    }

    /** Mapea el resumen calculado del proyecto a su DTO de salida. */
    public static ProjectSummaryResponse aResumen(Long projectId, String projectName, long totalTasks,
                                                   Map<TaskStatus, Long> byStatus, long overdue) {
        return new ProjectSummaryResponse(projectId, projectName, totalTasks, byStatus, overdue);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\service\\ProjectService.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\ProjectService.java`

<details>
<summary>109 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.model.User;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * ProjectService — la capa de negocio del lado Project. Cero HTTP aquí (el "no existe" se traduce con
 * orElseThrow -> ProjectNotFoundException; el advice le pone el 404).
 *
 * Dos decisiones que se ven aquí:
 *   - Project guarda un ownerId (Long), no un objeto User, así que 'crear' y 'reemplazar' manejan
 *     ese Long. 'crear' construye con id null y la BD asigna el id (IDENTITY).
 *   - 'tareasDe' usa la derived query taskRepository.findByProjectId(id) en vez de filtrar findAll()
 *     con un stream: el filtro lo hace la BD.
 */
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;   // para resolver el owner desde el username del JWT

    public ProjectService(ProjectRepository projectRepository, TaskRepository taskRepository,
                          UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    /** Todos los proyectos. */
    public List<Project> listar() {
        return projectRepository.findAll();
    }

    /** Un proyecto por id (el Optional sube tal cual: el controller decide 404 vs 200). */
    public Optional<Project> buscarPorId(Long id) {
        return projectRepository.findById(id);
    }

    /**
     * Las tareas de un proyecto, con la derived query taskRepository.findByProjectId(projectId):
     * el WHERE project_id = ? lo hace
     * la BD (viajan solo las filas del proyecto). "no existe el proyecto" (404) lo decide el
     * controller con buscarPorId; ESTE método, si el proyecto existe pero no tiene tareas, devuelve
     * [] (-> 200 con []). No son lo mismo.
     */
    public List<Task> tareasDe(Long projectId) {
        return taskRepository.findByProjectId(projectId);
    }

    /** Resume el total de tareas, sus estados y cuántas están vencidas. */
    public ProjectSummaryResponse resumen(Project proyecto) {
        List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
        for (TaskStatus estado : TaskStatus.values()) {
            porEstado.put(estado, 0L);
        }
        tareas.forEach(tarea -> porEstado.merge(tarea.getStatus(), 1L, Long::sum));
        long vencidas = tareas.stream().filter(Task::estaVencida).count();

        return ProjectMapper.aResumen(proyecto.getId(), proyecto.getName(), tareas.size(),
                porEstado, vencidas);
    }

    /**
     * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
     * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
     * Authentication). El dueño no lo decide el cliente ni una semilla: es QUIEN llama. createdAt = hoy;
     * id == null -> la BD lo asigna (IDENTITY).
     */
    public Project crear(ProjectRequest request, String ownerUsername) {
        User owner = userRepository.findByUsername(ownerUsername)
                .orElseThrow(() -> new UsernameNotFoundException(ownerUsername));
        Project nuevo = new Project(null, request.name(), request.description(),
                owner.getId(), LocalDate.now());
        return projectRepository.save(nuevo);
    }

    /**
     * Reemplazo COMPLETO (PUT): existe -> reconstruye con el MISMO id, conservando ownerId y createdAt
     * (el cliente no los toca); name y description vienen del request. save con id presente = update.
     * No existe -> 404.
     */
    public Project reemplazar(Long id, ProjectRequest request) {
        Project actual = projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        Project reemplazo = new Project(actual.getId(), request.name(), request.description(),
                actual.getOwnerId(), actual.getCreatedAt());
        return projectRepository.save(reemplazo);
    }

    /**
     * Elimina un proyecto (DELETE) con CASCADA MANUAL: borra primero sus tareas (regla "no Task sin
     * Project" — y además la FK task.project_id lo EXIGE: borrar el proyecto con tareas colgando daría
     * una violación de integridad) y luego el proyecto. No existe -> 404. La regla owner/ADMIN no
     * vive aquí: la aplica el @PreAuthorize del controller antes de llegar a este método.
     */
    public void eliminar(Long id) {
        projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        tareasDe(id).forEach(t -> taskRepository.deleteById(t.getId()));   // cascada manual (la FK obliga el orden)
        projectRepository.deleteById(id);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\test\\java\\com\\taskflow\\slice\\ProjectSummaryControllerTest.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\slice\ProjectSummaryControllerTest.java`

<details>
<summary>56 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.ProjectController;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.model.Project;
import com.taskflow.model.TaskStatus;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProjectSummaryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void getResumen_proyectoExistente_devuelve200ConCadaCampo() throws Exception {
        when(projectService.buscarPorId(2L))
                .thenReturn(Optional.of(new Project(2L, "App Móvil", "d", 1L, null)));
        when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
                2L, "App Móvil", 4,
                Map.of(TaskStatus.TODO, 1L, TaskStatus.IN_PROGRESS, 2L, TaskStatus.DONE, 1L),
                1));

        mockMvc.perform(get("/projects/2/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(2))
                .andExpect(jsonPath("$.projectName").value("App Móvil"))
                .andExpect(jsonPath("$.totalTasks").value(4))
                .andExpect(jsonPath("$.byStatus.TODO").value(1))
                .andExpect(jsonPath("$.byStatus.IN_PROGRESS").value(2))
                .andExpect(jsonPath("$.byStatus.DONE").value(1))
                .andExpect(jsonPath("$.overdue").value(1));
    }

    @Test
    void getResumen_proyectoInexistente_devuelve404() throws Exception {
        when(projectService.buscarPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/projects/99/summary"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\test\\java\\com\\taskflow\\unit\\ProjectSummaryServiceTest.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\unit\ProjectSummaryServiceTest.java`

<details>
<summary>62 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectSummaryServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService service;

    private final Project proyecto = new Project(2L, "App Móvil", "d", 1L, null);

    @Test
    void resumen_cuentaEstadosYVencidas() throws TaskValidationException {
        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
                tarea(1L, TaskStatus.TODO, LocalDate.now().minusDays(1)),
                tarea(2L, TaskStatus.TODO, null),
                tarea(3L, TaskStatus.IN_PROGRESS, null),
                tarea(4L, TaskStatus.DONE, LocalDate.now().minusDays(1))));

        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
        porEstado.put(TaskStatus.TODO, 2L);
        porEstado.put(TaskStatus.IN_PROGRESS, 1L);
        porEstado.put(TaskStatus.DONE, 1L);
        assertEquals(new ProjectSummaryResponse(2L, "App Móvil", 4, porEstado, 1),
                service.resumen(proyecto));
    }

    @Test
    void resumen_proyectoSinTareas_devuelveCerosYTodosLosEstados() {
        when(taskRepository.findByProjectId(2L)).thenReturn(List.of());

        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
        porEstado.put(TaskStatus.TODO, 0L);
        porEstado.put(TaskStatus.IN_PROGRESS, 0L);
        porEstado.put(TaskStatus.DONE, 0L);
        assertEquals(new ProjectSummaryResponse(2L, "App Móvil", 0, porEstado, 0),
                service.resumen(proyecto));
    }

    private Task tarea(Long id, TaskStatus estado, LocalDate vencimiento) throws TaskValidationException {
        return new Task(id, "Tarea " + id, "d", estado, Priority.MED, 2L, 1L, vencimiento);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>16s</sub>

### `rg`

**requestMatchers|anyRequest|/projects|Task\\.estaVencida|boolean estaVencida**

`"requestMatchers|anyRequest|/projects|Task\.estaVencida|boolean estaVencida" (src\main\java\com\taskflow)`

<details>
<summary>187 matches</summary>

```
[grep content: 142 matches across 8 file(s) under C:/Users/Enrique/taskflow-copilot-PunishedHeinrich/src/main/java/com/taskflow; delimited groups]

config/SecurityConfig.java (38 match(es)):
  48- 
  49-     /**
  50-      * La SecurityFilterChain. ORDEN de los matchers: de lo específico a lo general, y
  51:      * anyRequest().authenticated() SIEMPRE al final (declararlo antes de un permitAll ->
  52-      * IllegalStateException y la app NI ARRANCA).
  53-      */
  54-     @Bean
  61-                 // CORS ANTES que todo lo demas: sin esto, un frontend servido en otro origen
  62-                 // (localhost:5173, :3000, :4200...) ni siquiera llega. El navegador manda primero
  63-                 // un OPTIONS de preflight, ese OPTIONS no lleva token, cae en
  64:                 // anyRequest().authenticated() -> 401, y el navegador cancela la peticion real.
  65-                 // El sintoma que ve quien programa el front es un error de CORS que no menciona
  66-                 // autenticacion por ningun lado. Con .cors(), Spring Security atiende el preflight
  67-                 // ANTES de la cadena de autenticacion.
  76-                         .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
  77-                         // La UI estática (index.html, register.html,
  78-                         // projects.html, project.html, help.html y sus css/js), que vive
  79:                         // en src/main/resources/static/. Sin esta línea, anyRequest()
  80-                         // .authenticated() devuelve 401 hasta para "/" y el navegador no
  81-                         // llega ni a pintar el login: la UI no se puede servir desde aquí.
  82-                         // Solo GET, y solo la raíz o rutas con extensión — el API no usa
  83-                         // extensiones, así que no hay forma de que choquen.
  84:                         .requestMatchers(HttpMethod.GET,
  85-                                 "/", "/*.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
  86-                         // Público: login/registro y las herramientas de doc/consola.
  87:                         .requestMatchers("/auth/**").permitAll()
  88-                         // /info: metadatos del servicio (nombre + versión) — PÚBLICO para el smoke
  89-                         // test de un despliegue (curl http://<host>:8080/info). Sin esta línea
  90:                         // heredaría anyRequest().authenticated() -> 401 sin token, y el smoke test
  91-                         // no podría distinguir "no desplegado" de "desplegado y pidiendo login".
  92:                         .requestMatchers("/info").permitAll()
  93:                         .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
  94:                         .requestMatchers("/h2-console/**").permitAll()
  95-                         // Todo lo demás exige autenticación (sin token -> 401).
  96:                         .anyRequest().authenticated())
  97-                 // Stateless: el servidor no guarda sesión; cada request se autoexplica con su token.
  98-                 .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
  99-                 // Sin este entry point, el anónimo recibiría 403; lo forzamos a 401 JSON (la

model/Task.java (7 match(es)):
  149-     // ---- Comportamiento: vive CON los datos ----
  150- 
  151-     /** true si tiene fecha, ya pasó, y la tarea aún no está terminada. */
  152:     public boolean estaVencida() {
  153-         return dueDate != null && dueDate.isBefore(LocalDate.now()) && status != TaskStatus.DONE;
  154-     }
  155- 

dto/TaskRequest.java (1 match(es)):
  15-  * Qué NO viaja aquí y por qué (decisiones de diseño de la API):
  16-  *   - 'id':        lo asigna el repositorio; el cliente no lo elige (si no, mass assignment).
  17-  *   - 'status':    una tarea NACE en TODO; solo cambia por PATCH /tasks/{id}/status.
  18:  *   - 'projectId': viene del PATH al crear (POST /projects/{projectId}/tasks); una tarea no se muda
  19-  *                  de proyecto por PUT.
  20-  * El DTO define EXACTAMENTE lo que el cliente puede tocar. La entidad Task nunca cruza el controller.
  21-  *

service/TaskService.java (7 match(es)):
  113- 
  114-     /**
  115-      * Tareas vencidas de todos los proyectos (GET /tasks/overdue). La regla es la del
  116:      * dominio, Task.estaVencida(); el orden, TaskOrders.POR_FECHA: la más vencida primero.
  117-      */
  118-     public List<Task> vencidas() {
  119-         return repository.findAll().stream()

controller/TaskController.java (3 match(es)):
  74- 
  75-     /** GET /tasks/overdue — tareas vencidas de todos los proyectos, la más vencida primero. */
  76-     @Operation(summary = "Lista tareas vencidas",
  77:             description = "Tareas con fecha pasada que no están DONE (Task.estaVencida()), por dueDate ascendente.")
  78-     @GetMapping("/tasks/overdue")
  79-     public List<TaskResponse> getOverdueTasks() {
  80-         return taskService.vencidas().stream().map(TaskMapper::aResponse).toList();
  99-     }
  100- 
  101-     /**
  102:      * POST /projects/{projectId}/tasks — crea una tarea bajo un proyecto. 201 + header Location
  103-      * apuntando a donde el recurso SE LEE (/tasks/{id}), no a la URL de creación. @Valid dispara Bean
  104-      * Validation (400 si falla). Cableo: si el proyecto no existe -> 404 (ProjectNotFoundException).
  105-      */
  106-     @Operation(summary = "Crea una tarea dentro de un proyecto",
  107-             description = "El proyecto debe existir (404 si no). La tarea nace en estado TODO.")
  108:     @PostMapping("/projects/{projectId}/tasks")
  109-     public ResponseEntity<TaskResponse> createTask(@PathVariable("projectId") Long projectId,
  110-                                                    @Valid @RequestBody TaskRequest request)
  111-             throws TaskValidationException {

controller/ProjectController.java (84 match(es)):
  47-         this.projectService = projectService;
  48-     }
  49- 
  50:     /** GET /projects — todos los proyectos como ProjectResponse. */
  51-     @Operation(summary = "Lista todos los proyectos",
  52-             description = "Devuelve todos los proyectos como ProjectResponse (lista vacía si no hay ninguno).")
  53:     @GetMapping("/projects")
  54-     public List<ProjectResponse> getProjects() {
  55-         return projectService.listar().stream()
  56-                 .map(ProjectMapper::aResponse)
  57-                 .toList();
  58-     }
  59- 
  60:     /** GET /projects/{id} — 200 con ProjectResponse; 404 uniforme si no existe. */
  61-     @Operation(summary = "Obtiene un proyecto por id",
  62-             description = "200 con el ProjectResponse; 404 uniforme si el id no existe.")
  63:     @GetMapping("/projects/{id}")
  64-     public ProjectResponse getProject(@PathVariable("id") Long id) {
  65-         Project proyecto = projectService.buscarPorId(id)
  66-                 .orElseThrow(() -> new ProjectNotFoundException(id));
  68-     }
  69- 
  70-     /**
  71:      * GET /projects/{id}/tasks — las tareas de un proyecto como TaskResponse. Distinción clave:
  72-      * proyecto inexistente -> 404 (orElseThrow); proyecto sin tareas -> 200 con []. El filtro
  73-      * ?status= es opcional (mismo enum que /tasks). Delega en ProjectService.tareasDe.
  74-      */
  75-     @Operation(summary = "Lista las tareas de un proyecto",
  76-             description = "Tareas del proyecto como TaskResponse; 404 si el proyecto no existe, 200 con [] si no tiene tareas. Filtro opcional ?status=.")
  77:     @GetMapping("/projects/{id}/tasks")
  78-     public List<TaskResponse> getTareasDeProyecto(
  79-             @PathVariable("id") Long id,
  80-             @RequestParam(name = "status", required = false) TaskStatus status) {   // status: opcional
  87-         return tareas.stream().map(TaskMapper::aResponse).toList();
  88-     }
  89- 
  90:     /** GET /projects/{id}/summary — resumen de tareas; 404 uniforme si el proyecto no existe. */
  91-     @Operation(summary = "Obtiene el resumen de tareas de un proyecto",
  92-             description = "Devuelve el total, el conteo por estado y las tareas vencidas. 404 si el proyecto no existe.")
  93:     @GetMapping("/projects/{id}/summary")
  94-     public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
  95-         Project proyecto = projectService.buscarPorId(id)
  96-                 .orElseThrow(() -> new ProjectNotFoundException(id));
  98-     }
  99- 
  100-     /**
  101:      * POST /projects — 201 + Location a /projects/{id}. @Valid dispara Bean Validation (400 si falla).
  102-      * El owner sale del JWT — el Authentication (inyectado por Spring Security) trae el username
  103-      * del token; el service lo resuelve a ownerId. El dueño es QUIEN crea, no una constante.
  104-      */
  105-     @Operation(summary = "Crea un proyecto",
  106-             description = "El owner se toma del usuario autenticado (el username del JWT).")
  107:     @PostMapping("/projects")
  108-     public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest request,
  109-                                                          Authentication authentication) {
  110-         Project creado = projectService.crear(request, authentication.getName());
  111-         URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
  112:                 .path("/projects/{id}")
  113-                 .buildAndExpand(creado.getId())
  114-                 .toUri();
  115-         return ResponseEntity.created(location).body(ProjectMapper.aResponse(creado));
  116-     }
  117- 
  118:     /** PUT /projects/{id} — reemplazo COMPLETO. 200 con ProjectResponse; 404 si no existe. */
  119-     @Operation(summary = "Reemplaza un proyecto",
  120-             description = "Conserva id, owner y createdAt; name y description vienen del cuerpo.")
  121:     @PutMapping("/projects/{id}")
  122-     public ProjectResponse updateProject(@PathVariable("id") Long id,
  123-                                          @Valid @RequestBody ProjectRequest request) {
  124-         Project actualizado = projectService.reemplazar(id, request);
  126-     }
  127- 
  128-     /**
  129:      * DELETE /projects/{id} — 204 No Content; 404 si no existe. Borra en cascada las tareas del
  130-      * proyecto (regla "no Task sin Project").
  131-      *
  132-      * La regla de negocio, aplicada: @PreAuthorize se evalúa ANTES del método: pasa si el
  137-     @Operation(summary = "Borra un proyecto y sus tareas",
  138-             description = "Solo ADMIN o el owner. Un USER no-owner recibe 403.")
  139-     @PreAuthorize("hasRole('ADMIN') or @projectSecurity.esOwner(#id, authentication.name)")
  140:     @DeleteMapping("/projects/{id}")
  141-     public ResponseEntity<Void> deleteProject(@PathVariable("id") Long id) {
  142-         projectService.eliminar(id);
  143-         return ResponseEntity.noContent().build();

controller/InfoController.java (1 match(es)):
  19-  * externa. Cambiarla es metadato de versión, no una feature.
  20-  *
  21-  * OJO seguridad: sin la línea permitAll("/info") en SecurityConfig, este endpoint hereda
  22:  * anyRequest().authenticated() y responde 401 sin token — el curl del deploy fallaría. El test de
  23-  * integración (200 SIN token) atrapa justo ese olvido.
  24-  */
  25- @RestController

exception/ProjectNotFoundException.java (1 match(es)):
  7-  *
  8-  * Gemela de TaskNotFoundException: UNCHECKED (extiende RuntimeException), guarda el id que no
  9-  * se encontró y sube sola hasta el advice. La usan ProjectService (GET/PUT/DELETE de un proyecto
  10:  * inexistente) y el cableo Task↔Project (POST /projects/{id}/tasks contra un proyecto que no existe).
  11-  */
  12- public class ProjectNotFoundException extends RuntimeException {
  13- 

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>16s</sub>

### `rg`

**ProjectNotFoundException|ErrorResponse|@WebMvcTest\\(ProjectController**

`"ProjectNotFoundException|ErrorResponse|@WebMvcTest\(ProjectController" (src)`

<details>
<summary>162 matches</summary>

```
[grep content: 105 matches across 8 file(s) under C:/Users/Enrique/taskflow-copilot-PunishedHeinrich/src; delimited groups]

main/java/com/taskflow/advice/GlobalExceptionHandler.java (61 match(es)):
  1- package com.taskflow.advice;
  2- 
  3: import com.taskflow.dto.ErrorResponse;
  4: import com.taskflow.exception.ProjectNotFoundException;
  5- import com.taskflow.exception.TaskNotFoundException;
  6- import com.taskflow.exception.TaskStateException;
  25-  *
  26-  * @RestControllerAdvice = @ControllerAdvice + @ResponseBody: cada método devuelve el cuerpo JSON
  27:  * directo. Cada @ExceptionHandler ataja UN tipo (o una lista de tipos) y lo traduce al ErrorResponse
  28-  * uniforme con su status. Spring elige el handler MÁS ESPECÍFICO declarado.
  29-  *
  43- 
  44-     /** 404 — recurso inexistente. Un solo handler para las dos excepciones de "no encontrado". */
  45:     @ExceptionHandler({TaskNotFoundException.class, ProjectNotFoundException.class})
  46:     public ResponseEntity<ErrorResponse> handleNotFound(RuntimeException ex) {
  47-         return construir(HttpStatus.NOT_FOUND, ex.getMessage(), List.of());
  48-     }
  54-      */
  55-     @ExceptionHandler(TaskValidationException.class)
  56:     public ResponseEntity<ErrorResponse> handleTaskValidation(TaskValidationException ex) {
  57-         return construir(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of());
  58-     }
  64-      */
  65-     @ExceptionHandler(MethodArgumentNotValidException.class)
  66:     public ResponseEntity<ErrorResponse> handleBeanValidation(MethodArgumentNotValidException ex) {
  67-         List<String> errores = ex.getBindingResult().getFieldErrors().stream()
  68-                 .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
  77-      */
  78-     @ExceptionHandler(HttpMessageNotReadableException.class)
  79:     public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
  80-         return construir(HttpStatus.BAD_REQUEST, "JSON malformado o valor ilegible.", List.of());
  81-     }
  87-      */
  88-     @ExceptionHandler(TaskStateException.class)
  89:     public ResponseEntity<ErrorResponse> handleState(TaskStateException ex) {
  90-         return construir(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), List.of());
  91-     }
  96-      */
  97-     @ExceptionHandler(UsernameAlreadyExistsException.class)
  98:     public ResponseEntity<ErrorResponse> handleUsernameExists(UsernameAlreadyExistsException ex) {
  99-         return construir(HttpStatus.CONFLICT, ex.getMessage(), List.of());
  100-     }
  107-      */
  108-     @ExceptionHandler(BadCredentialsException.class)
  109:     public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
  110-         return construir(HttpStatus.UNAUTHORIZED, "Credenciales inválidas.", List.of());
  111-     }
  113-     /**
  114-      * 400 para un path variable de tipo ilegible: GET /tasks/abc (id no numérico) sin este handler da
  115:      * un 400 default sin cuerpo uniforme; aquí lo unificamos al ErrorResponse.
  116-      */
  117-     @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  118:     public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
  119-         return construir(HttpStatus.BAD_REQUEST,
  120-                 "El parámetro '" + ex.getName() + "' tiene un valor ilegible.", List.of());
  122- 
  123-     /** Fábrica del cuerpo uniforme: mismo formato para todos los status. */
  124:     private ResponseEntity<ErrorResponse> construir(HttpStatus status, String message, List<String> errors) {
  125:         ErrorResponse cuerpo = new ErrorResponse(Instant.now(), status.value(), message, errors);
  126-         return ResponseEntity.status(status).body(cuerpo);
  127-     }

main/java/com/taskflow/controller/ProjectController.java (20 match(es)):
  5- import com.taskflow.dto.ProjectSummaryResponse;
  6- import com.taskflow.dto.TaskResponse;
  7: import com.taskflow.exception.ProjectNotFoundException;
  8- import com.taskflow.mapper.ProjectMapper;
  9- import com.taskflow.mapper.TaskMapper;
  64-     public ProjectResponse getProject(@PathVariable("id") Long id) {
  65-         Project proyecto = projectService.buscarPorId(id)
  66:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  67-         return ProjectMapper.aResponse(proyecto);
  68-     }
  80-             @RequestParam(name = "status", required = false) TaskStatus status) {   // status: opcional
  81-         projectService.buscarPorId(id)
  82:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  83-         List<Task> tareas = projectService.tareasDe(id);
  84-         if (status != null) {                          // filtro opcional por estado
  94-     public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
  95-         Project proyecto = projectService.buscarPorId(id)
  96:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  97-         return projectService.resumen(proyecto);
  98-     }

main/java/com/taskflow/controller/TaskController.java (3 match(es)):
  4- import com.taskflow.dto.TaskResponse;
  5- import com.taskflow.dto.TaskStatusUpdateRequest;
  6: import com.taskflow.exception.ProjectNotFoundException;
  7- import com.taskflow.exception.TaskNotFoundException;
  8- import com.taskflow.exception.TaskValidationException;
  102-      * POST /projects/{projectId}/tasks — crea una tarea bajo un proyecto. 201 + header Location
  103-      * apuntando a donde el recurso SE LEE (/tasks/{id}), no a la URL de creación. @Valid dispara Bean
  104:      * Validation (400 si falla). Cableo: si el proyecto no existe -> 404 (ProjectNotFoundException).
  105-      */
  106-     @Operation(summary = "Crea una tarea dentro de un proyecto",
  111-             throws TaskValidationException {
  112-         projectService.buscarPorId(projectId)
  113:                 .orElseThrow(() -> new ProjectNotFoundException(projectId));
  114-         Task creada = taskService.crear(request, projectId);
  115-         URI location = ServletUriComponentsBuilder.fromCurrentContextPath()

main/java/com/taskflow/service/ProjectService.java (4 match(es)):
  3- import com.taskflow.dto.ProjectRequest;
  4- import com.taskflow.dto.ProjectSummaryResponse;
  5: import com.taskflow.exception.ProjectNotFoundException;
  6- import com.taskflow.mapper.ProjectMapper;
  7- import com.taskflow.model.Project;
  23- /**
  24-  * ProjectService — la capa de negocio del lado Project. Cero HTTP aquí (el "no existe" se traduce con
  25:  * orElseThrow -> ProjectNotFoundException; el advice le pone el 404).
  26-  *
  27-  * Dos decisiones que se ven aquí:
  101-     public Project reemplazar(Long id, ProjectRequest request) {
  102-         Project actual = projectRepository.findById(id)
  103:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  104-         Project reemplazo = new Project(actual.getId(), request.name(), request.description(),
  105-                 actual.getOwnerId(), actual.getCreatedAt());
  115-     public void eliminar(Long id) {
  116-         projectRepository.findById(id)
  117:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  118-         tareasDe(id).forEach(t -> taskRepository.deleteById(t.getId()));   // cascada manual (la FK obliga el orden)
  119-         projectRepository.deleteById(id);

main/java/com/taskflow/exception/ProjectNotFoundException.java (3 match(es)):
  2- 
  3- /**
  4:  * ProjectNotFoundException — se lanza cuando se busca un proyecto por id y NO existe. El
  5-  * GlobalExceptionHandler la mapea a 404, en el MISMO handler que TaskNotFoundException (un solo
  6-  * @ExceptionHandler con dos tipos).
  10-  * inexistente) y el cableo Task↔Project (POST /projects/{id}/tasks contra un proyecto que no existe).
  11-  */
  12: public class ProjectNotFoundException extends RuntimeException {
  13- 
  14-     private final Long id;
  15- 
  16:     public ProjectNotFoundException(Long id) {
  17-         super("No existe proyecto con id " + id + ".");
  18-         this.id = id;

test/java/com/taskflow/slice/ProjectSummaryControllerTest.java (1 match(es)):
  23- import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
  24- 
  25: @WebMvcTest(ProjectController.class)
  26- @AutoConfigureMockMvc(addFilters = false)
  27- class ProjectSummaryControllerTest {

main/java/com/taskflow/dto/ErrorResponse.java (12 match(es)):
  5- 
  6- /**
  7:  * ErrorResponse — el cuerpo JSON UNIFORME de todos los errores de la API. Un solo formato
  8-  * para 400/404/422/500: nada de que cada excepción invente su respuesta.
  9-  *
  14-  *
  15-  * Alternativa: Spring trae ProblemDetail (RFC 9457) como formato estándar del mundo real; este
  16:  * proyecto usa su propio ErrorResponse para que el advice quede escrito a mano, a la vista.
  17-  */
  18: public record ErrorResponse(
  19-         Instant timestamp,
  20-         int status,

test/java/com/taskflow/slice/ProjectControllerTest.java (1 match(es)):
  46-  * seguridad se deja a integration/.)
  47-  */
  48: @WebMvcTest(ProjectController.class)
  49- @AutoConfigureMockMvc(addFilters = false)
  50- class ProjectControllerTest {

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>16s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\model\\Task.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\model\Task.java`

<details>
<summary>226 lines</summary>

```
package com.taskflow.model;

import com.taskflow.exception.TaskValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Task — entidad central del dominio TaskFlow (persistida con JPA).
 *
 * Es una clase de dominio normal (8 campos, validaciones, comportamiento): NO hay un "modelo de
 * BD" aparte. Lo que la hace entidad, todo por anotación:
 *   - @Entity + @Table(name = "tasks"): esta clase mapea a la tabla TASKS.
 *   - @Id + @GeneratedValue(IDENTITY): el id lo asigna la BD (columna autoincremental). Nada de
 *     secuencia manual en Java: el id lo pone la BD y nadie más.
 *   - @Enumerated(STRING) en status y priority: se guardan como TEXTO ('TODO'), NUNCA como ORDINAL
 *     (0,1,2): reordenar o insertar un enum corrompería datos históricos. El orden LOW,MED,HIGH
 *     es contrato del SORT (compareTo), no del almacenamiento.
 *   - relación @ManyToOne Task->Project (patrón "asociación de solo lectura"): la COLUMNA la
 *     manda el escalar 'projectId' (por eso Task.crear, TaskService, mappers y DTOs hablan de projectId);
 *     el objeto 'project' solo NAVEGA. Frase ancla: "la columna manda; el objeto navega".
 *
 * Tensión JPA vs validaciones: JPA rehidrata
 * por reflexión con un constructor sin args protegido, SIN pasar por las validaciones. Está bien:
 * Task.crear(...) sigue siendo el ÚNICO camino de CREACIÓN de negocio; JPA solo REHIDRATA datos que
 * ya existían (la distinción crear/rehidratar).
 *
 * OJO: las columnas persistentes NO pueden ser 'final' (JPA las escribe por reflexión tras el no-arg);
 * por eso title/description/projectId/dueDate no son 'final'. La inmutabilidad
 * de negocio la sigue garantizando la ausencia de setters públicos para esos campos.
 */
@Entity
@Table(name = "tasks")
public class Task implements Comparable<Task> {

    // Reglas de longitud del título (regla de negocio).
    private static final int TITULO_MIN = 3;
    private static final int TITULO_MAX = 120;

    // id nace null; lo asigna la BD (IDENTITY). Ver setId (uso interno de JPA/repo).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    private String description;                 // por convención -> columna DESCRIPTION

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;                  // texto 'TODO'/'IN_PROGRESS'/'DONE' (nunca 0/1/2)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;                  // texto 'LOW'/'MED'/'HIGH'

    // La COLUMNA project_id la posee este escalar (insertable/updatable por default). Sigue siendo
    // el dueño: Task.crear, el mapper y el servicio hablan con projectId, no con el objeto.
    @Column(name = "project_id", nullable = false)
    private Long projectId;

    // assigneeId se queda Long a secas (juicio explícito): es nullable, NUNCA navegamos al User
    // completo al leer tareas, y las derived queries operan igual. No toda FK necesita ser objeto:
    // mapea objeto cuando NAVEGAS, deja el id cuando solo REFERENCIAS.
    @Column(name = "assignee_id")
    private Long assigneeId;

    private LocalDate dueDate;                  // por convención -> columna DUE_DATE (camelCase->snake_case)

    /**
     * Asociación de SOLO LECTURA hacia el proyecto. Comparte la MISMA columna project_id con
     * el escalar de arriba, pero marcada insertable=false/updatable=false: no escribe la columna (el
     * escalar lo hace), solo permite NAVEGAR (task.getProject().getName()). LAZY: no se carga hasta
     * que se toca — y fuera de una sesión abierta, tocarla lanza LazyInitializationException (por eso
     * la API responde con DTOs, nunca con la entidad).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", insertable = false, updatable = false)
    private Project project;

    /**
     * Constructor NO-ARG protegido: EXCLUSIVO de JPA (rehidratación por reflexión). Nunca es un camino
     * de creación de negocio. Su existencia es obligatoria para cualquier @Entity: sin él, al arrancar
     * Hibernate lanza "No default constructor for entity: com.taskflow.model.Task".
     */
    protected Task() {
        // solo para JPA: rehidratación, nunca creación de negocio
    }

    /**
     * Constructor de REHIDRATACIÓN: reconstruye una tarea que YA existía (semilla del DataSeeder,
     * datos releídos). Valida las INVARIANTES que siempre deben cumplirse (título y proyecto), pero
     * NO la regla temporal de dueDate: una tarea vencida es un dato válido que hay que poder releer.
     */
    public Task(Long id, String title, String description, TaskStatus status,
                Priority priority, Long projectId, Long assigneeId, LocalDate dueDate)
            throws TaskValidationException {
        // Invariante 1: título obligatorio, 3-120 chars.
        if (title == null || title.isBlank()) {
            throw new TaskValidationException("El título es obligatorio (no puede ir vacío).");
        }
        if (title.length() < TITULO_MIN || title.length() > TITULO_MAX) {
            throw new TaskValidationException(
                    "El título debe tener entre " + TITULO_MIN + " y " + TITULO_MAX
                            + " caracteres; recibí " + title.length() + ": \"" + title + "\".");
        }
        // Invariante 2: una tarea no puede existir sin proyecto (regla de negocio).
        if (projectId == null) {
            throw new TaskValidationException(
                    "Una tarea no puede existir sin proyecto (projectId == null).");
        }
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.projectId = projectId;
        this.assigneeId = assigneeId;
        this.dueDate = dueDate;
    }

    /**
     * Factory de CREACIÓN de negocio: añade la regla temporal (dueDate no en el pasado) y delega en
     * el constructor. id nace null, status nace TODO. La usan el mapper y el servicio tal cual: que
     * Task sea @Entity no cambia esta firma.
     */
    public static Task crear(String title, String description, Priority priority,
                             LocalDate dueDate, Long projectId, Long assigneeId)
            throws TaskValidationException {
        if (dueDate != null && dueDate.isBefore(LocalDate.now())) {
            throw new TaskValidationException(
                    "La fecha límite no puede estar en el pasado: " + dueDate + ".");
        }
        return new Task(null, title, description, TaskStatus.TODO, priority, projectId, assigneeId, dueDate);
    }

    // ---- Comportamiento: vive CON los datos ----

    /** true si tiene fecha, ya pasó, y la tarea aún no está terminada. */
    public boolean estaVencida() {
        return dueDate != null && dueDate.isBefore(LocalDate.now()) && status != TaskStatus.DONE;
    }

    // ---- Getters ----

    public Long getId() {
        return id;
    }

    /** Uso interno (JPA/repo) para el id autoincremental. Nadie más lo llama a mano. */
    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Priority getPriority() {
        return priority;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    /**
     * Navega al proyecto asociado (asociación de solo lectura). Fuera de una sesión JPA abierta puede
     * lanzar LazyInitializationException (por eso la API expone DTOs, no la entidad). En el runtime
     * nadie del camino principal lo usa; existe para NAVEGAR cuando haga falta.
     */
    public Project getProject() {
        return project;
    }

    // ---- Setters SOLO donde el dominio muta ----

    /**
     * Cambia el estado aplicando la regla de negocio: no se puede pasar a DONE una tarea sin
     * responsable (assigneeId). La regla vive AQUÍ, no en el servicio ni en el controller.
     */
    public void setStatus(TaskStatus status) throws TaskValidationException {
        if (status == TaskStatus.DONE && assigneeId == null) {
            throw new TaskValidationException(
                    "No se puede marcar como " + TaskStatus.DONE
                            + " una tarea sin responsable: \"" + title + "\".");
        }
        this.status = status;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    // ---- Identidad de ENTIDAD por id (literalmente lo que hace JPA) ----

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Task otra = (Task) o;
        return Objects.equals(id, otra.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // ---- Orden natural por prioridad (Comparable) ----

    @Override
    public int compareTo(Task otra) {
        return this.priority.compareTo(otra.priority);
    }

    @Override
    public String toString() {
        return "Task{id=" + id
                + ", title='" + title + '\''
                + ", status=" + status
                + ", priority=" + priority
                + ", assigneeId=" + (assigneeId == null ? "sin asignar" : assigneeId)
                + ", dueDate=" + (dueDate == null ? "sin fecha" : dueDate)
                + (estaVencida() ? " *VENCIDA*" : "")
                + '}';
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>20s</sub>

### `rg`

**401|UNAUTHORIZED|sinToken|sin\_token|unauth|anyRequest|authenticated**

`"401|UNAUTHORIZED|sinToken|sin_token|unauth|anyRequest|authenticated" (src\test)`

<details>
<summary>66 matches</summary>

```
[grep content: 47 matches across 5 file(s) under C:/Users/Enrique/taskflow-copilot-PunishedHeinrich/src/test/java/com/taskflow; delimited groups]

slice/ProjectControllerTest.java (5 match(es)):
  37-  * @WebMvcTest + @MockitoBean del service + addFilters=false + @MockitoBean del filtro JWT.
  38-  *
  39:  * La seguridad (owner/ADMIN en el DELETE, 401/403) NO se prueba aquí: vive en integration/SecurityRulesTest
  40-  * con token real. En el slice solo se verifica el CONTRATO web (200/201/400/404 + JSON).
  41-  *

slice/TaskControllerTest.java (1 match(es)):
  49-  *   2. @MockitoBean del/los service(s) -> el colaborador ausente, programado con when(...).
  50-  *   3. @AutoConfigureMockMvc(addFilters = false) -> la seguridad NO se prueba en el slice: se prueba
  51:  *      donde vive, en integration/. Sin esto, el slice aplica la seguridad default de Boot y TODO da 401.
  52-  *
  53-  * Tropiezo típico: el slice ESCANEA los Filter @Component, y JwtAuthenticationFilter arrastra

integration/AuthControllerTest.java (2 match(es)):
  89- 
  90-     @Test
  91:     void login_passwordMalo_devuelve401() throws Exception {
  92-         String body = """
  93-                 { "username": "ana", "password": "password-incorrecto" }
  98-                         .content(body))
  99-                 .andExpect(status().isUnauthorized())
  100:                 .andExpect(jsonPath("$.status").value(401));
  101-     }
  102- }

integration/InfoControllerTest.java (11 match(es)):
  19-  * @SpringBootTest + MockMvc, perfil test (H2 en memoria). Se escribe PRIMERO, con la expectativa
  20-  * "200 SIN token"; sin la línea permitAll("/info") en SecurityConfig el endpoint hereda
  21:  * anyRequest().authenticated() y responde 401 -> el test ROJO obliga a añadir el permitAll (TDD
  22-  * relámpago). Con la línea puesta: verde.
  23-  *
  33- 
  34-     @Test
  35:     void getInfo_sinToken_devuelve200ConAppYVersion() throws Exception {
  36:         // SIN header Authorization: /info debe ser público (permitAll). Si falta la regla -> 401 y el test cae.
  37-         mockMvc.perform(get("/info"))
  38-                 .andExpect(status().isOk())

integration/SecurityRulesTest.java (28 match(es)):
  24-  * @WithMockUser porque brincaría el filtro JWT, justo la pieza que se quiere probar.
  25-  *
  26:  * Cierra la tabla 401 vs 403 con evidencia (sin token 401; con token 200; luis no-owner 403; owner/admin
  27-  * 204), más un parametrizado de rutas protegidas sin token.
  28-  */
  50- 
  51-     /**
  52:      * Rutas protegidas SIN token -> 401, en un solo parametrizado. Cada ruta
  53-      * es un test independiente en el reporte; añadir una ruta protegida = añadir un string, no un método.
  54-      */
  55:     @ParameterizedTest(name = "GET {0} sin token → 401")
  56-     @ValueSource(strings = {"/projects", "/tasks", "/projects/1/tasks"})
  57:     void rutaProtegida_sinToken_devuelve401(String ruta) throws Exception {
  58-         mockMvc.perform(get(ruta))
  59-                 .andExpect(status().isUnauthorized());
  69-     @Test
  70-     void deleteProject_comoLuisNoOwner_devuelve403() throws Exception {
  71:         // luis (USER) no es owner del proyecto 1 (es de ana) ni ADMIN -> 403 (NO 401: la API sabe quién es).
  72-         String token = tokenDe("luis", "luis123");
  73-         mockMvc.perform(delete("/projects/1").header("Authorization", "Bearer " + token))
  91-     /**
  92-      * Token MANIPULADO: se altera un carácter de la firma. El parser lanza DENTRO del filtro
  93:      * JWT; el try/catch del filtro responde 401 (no 500).
  94-      */
  95-     @Test
  96:     void getProjects_conTokenManipulado_devuelve401() throws Exception {
  97-         String token = tokenDe("ana", "ana123");
  98-         String[] parts = token.split("\\.");

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>31s</sub>

### Copilot

| # | Gravedad | Archivo:línea | Punto de la checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Sugerencia | `ProjectSummaryControllerTest.java:26`; `SecurityRulesTest.java:56` | Tests que prueban algo | El slice desactiva los filtros y no comprueba el 401. La configuración actual sí protege la ruta con `anyRequest().authenticated()`, pero la prueba parametrizada de rutas protegidas no incluye `/projects/1/summary`. | Añadir esa ruta a la prueba de seguridad existente. |

El alcance coincide con la especificación y el diff no modifica ni desactiva tests existentes. Se reutiliza `Task.estaVencida()`, y el contrato, las respuestas 200/404 y los casos unitarios y slice requeridos están cubiertos.

**Casos sin test:** petición sin token a `/projects/{id}/summary` (401).

Veredicto: APROBADO

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
