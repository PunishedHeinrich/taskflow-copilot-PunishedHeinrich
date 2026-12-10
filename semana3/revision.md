# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `c9ebe281-81b7-4b6c-a48b-489376fe2430`  
> - **Started:** 12/10/2026, 6:50:06 AM  
> - **Duration:** 27s  
> - **Exported:** 12/10/2026, 6:50:34 AM  

---

<sub>2s</sub>

### Warning

MCP servers: 1 still pending (taskflow). Open /mcp for details.

---

<sub>2s</sub>

### User

Revisa semana3/proyecto-final.diff contra la especificación specs/progress.md.

---

<sub>4s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\semana3\\proyecto-final.diff.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\semana3\proyecto-final.diff`

<details>
<summary>254 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/ReportController.java b/src/main/java/com/taskflow/controller/ReportController.java
new file mode 100644
index 0000000..3f8bb44
--- /dev/null
+++ b/src/main/java/com/taskflow/controller/ReportController.java
@@ -0,0 +1,30 @@
+package com.taskflow.controller;
+
+import com.taskflow.dto.ProjectProgressResponse;
+import com.taskflow.service.ProjectService;
+import io.swagger.v3.oas.annotations.Operation;
+import io.swagger.v3.oas.annotations.tags.Tag;
+import org.springframework.web.bind.annotation.GetMapping;
+import org.springframework.web.bind.annotation.RestController;
+
+import java.util.List;
+
+/** Endpoints HTTP de reportes. */
+@RestController
+@Tag(name = "Reports", description = "Reportes de avance de los proyectos.")
+public class ReportController {
+
+    private final ProjectService projectService;
+
+    public ReportController(ProjectService projectService) {
+        this.projectService = projectService;
+    }
+
+    /** GET /reports/progress — avance de todos los proyectos, ordenados por id. */
+    @Operation(summary = "Obtiene el avance de todos los proyectos",
+            description = "Devuelve el total de tareas, las terminadas y su porcentaje por proyecto.")
+    @GetMapping("/reports/progress")
+    public List<ProjectProgressResponse> getProgress() {
+        return projectService.progresoPorProyecto();
+    }
+}
diff --git a/src/main/java/com/taskflow/dto/ProjectProgressResponse.java b/src/main/java/com/taskflow/dto/ProjectProgressResponse.java
new file mode 100644
index 0000000..50c32ea
--- /dev/null
+++ b/src/main/java/com/taskflow/dto/ProjectProgressResponse.java
@@ -0,0 +1,13 @@
+package com.taskflow.dto;
+
+/**
+ * Respuesta de avance de un proyecto para GET /reports/progress.
+ */
+public record ProjectProgressResponse(
+        Long projectId,
+        String projectName,
+        long totalTasks,
+        long doneTasks,
+        double percentDone
+) {
+}
diff --git a/src/main/java/com/taskflow/mapper/ProjectMapper.java b/src/main/java/com/taskflow/mapper/ProjectMapper.java
index bd959eb..c0b7582 100644
--- a/src/main/java/com/taskflow/mapper/ProjectMapper.java
+++ b/src/main/java/com/taskflow/mapper/ProjectMapper.java
@@ -2,6 +2,7 @@ package com.taskflow.mapper;
 
 import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.dto.ProjectResponse;
+import com.taskflow.dto.ProjectProgressResponse;
 import com.taskflow.model.Project;
 import com.taskflow.model.TaskStatus;
 
@@ -31,4 +32,11 @@ public final class ProjectMapper {
                                                    Map<TaskStatus, Long> byStatus, long overdue) {
         return new ProjectSummaryResponse(projectId, projectName, totalTasks, byStatus, overdue);
     }
+
+    /** Mapea el avance calculado del proyecto a su DTO de salida. */
+    public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks, long doneTasks,
+                                                     double percentDone) {
+        return new ProjectProgressResponse(proyecto.getId(), proyecto.getName(),
+                totalTasks, doneTasks, percentDone);
+    }
 }
diff --git a/src/main/java/com/taskflow/service/ProjectService.java b/src/main/java/com/taskflow/service/ProjectService.java
index 39eac33..a2f58c7 100644
--- a/src/main/java/com/taskflow/service/ProjectService.java
+++ b/src/main/java/com/taskflow/service/ProjectService.java
@@ -1,6 +1,7 @@
 package com.taskflow.service;
 
 import com.taskflow.dto.ProjectRequest;
+import com.taskflow.dto.ProjectProgressResponse;
 import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.exception.ProjectNotFoundException;
 import com.taskflow.mapper.ProjectMapper;
@@ -15,6 +16,7 @@ import org.springframework.security.core.userdetails.UsernameNotFoundException;
 import org.springframework.stereotype.Service;
 
 import java.time.LocalDate;
+import java.util.Comparator;
 import java.util.EnumMap;
 import java.util.List;
 import java.util.Map;
@@ -79,6 +81,24 @@ public class ProjectService {
                 porEstado, vencidas);
     }
 
+    /** Calcula el avance de todos los proyectos, incluidos los que no tienen tareas. */
+    public List<ProjectProgressResponse> progresoPorProyecto() {
+        return projectRepository.findAll().stream()
+                .sorted(Comparator.comparing(Project::getId))
+                .map(proyecto -> {
+                    List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
+                    long totalTasks = tareas.size();
+                    long doneTasks = tareas.stream()
+                            .filter(tarea -> tarea.getStatus() == TaskStatus.DONE)
+                            .count();
+                    double percentDone = totalTasks == 0
+                            ? 0.0
+                            : Math.round((doneTasks * 100.0 / totalTasks) * 10.0) / 10.0;
+                    return ProjectMapper.aProgreso(proyecto, totalTasks, doneTasks, percentDone);
+                })
+                .toList();
+    }
+
     /**
      * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
      * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
diff --git a/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java b/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java
new file mode 100644
index 0000000..73b4f5b
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java
@@ -0,0 +1,54 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.ReportController;
+import com.taskflow.dto.ProjectProgressResponse;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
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
+/** Slice web de GET /reports/progress. */
+@WebMvcTest(ReportController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class ProgresoProyectosControllerTest {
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
+    void getProgress_devuelve200ConCadaCampoDeLosDosProyectos() throws Exception {
+        when(projectService.progresoPorProyecto()).thenReturn(List.of(
+                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
+                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3)));
+
+        mockMvc.perform(get("/reports/progress"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$[0].projectId").value(1))
+                .andExpect(jsonPath("$[0].projectName").value("Plataforma TaskFlow"))
+                .andExpect(jsonPath("$[0].totalTasks").value(5))
+                .andExpect(jsonPath("$[0].doneTasks").value(1))
+                .andExpect(jsonPath("$[0].percentDone").value(20.0))
+                .andExpect(jsonPath("$[1].projectId").value(2))
+                .andExpect(jsonPath("$[1].projectName").value("App Móvil"))
+                .andExpect(jsonPath("$[1].totalTasks").value(3))
+                .andExpect(jsonPath("$[1].doneTasks").value(1))
+                .andExpect(jsonPath("$[1].percentDone").value(33.3));
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java b/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java
new file mode 100644
index 0000000..db06681
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java
@@ -0,0 +1,68 @@
+package com.taskflow.unit;
+
+import com.taskflow.dto.ProjectProgressResponse;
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
+import java.util.List;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.mockito.Mockito.when;
+
+/** Unit del cálculo de avance de proyectos, sin contexto Spring. */
+@ExtendWith(MockitoExtension.class)
+class ProgresoProyectosServiceTest {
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
+    @Test
+    void progresoPorProyecto_cuentaRedondeaYOrdena() throws TaskValidationException {
+        Project proyecto1 = new Project(1L, "Plataforma TaskFlow", "d", 1L, null);
+        Project proyecto2 = new Project(2L, "App Móvil", "d", 1L, null);
+        Project proyecto3 = new Project(3L, "Migración Legacy", "d", 1L, null);
+        when(projectRepository.findAll()).thenReturn(List.of(proyecto3, proyecto1, proyecto2));
+        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(
+                tarea(1L, 1L, TaskStatus.DONE),
+                tarea(2L, 1L, TaskStatus.TODO),
+                tarea(3L, 1L, TaskStatus.TODO),
+                tarea(4L, 1L, TaskStatus.IN_PROGRESS),
+                tarea(5L, 1L, TaskStatus.TODO)));
+        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
+                tarea(6L, 2L, TaskStatus.DONE),
+                tarea(7L, 2L, TaskStatus.TODO),
+                tarea(8L, 2L, TaskStatus.IN_PROGRESS)));
+        when(taskRepository.findByProjectId(3L)).thenReturn(List.of());
+
+        assertEquals(List.of(
+                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
+                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3),
+                new ProjectProgressResponse(3L, "Migración Legacy", 0, 0, 0.0)),
+                service.progresoPorProyecto());
+    }
+
+    private Task tarea(Long id, Long projectId, TaskStatus status) throws TaskValidationException {
+        return new Task(id, "Tarea " + id, "d", status, Priority.MED, projectId, 1L, null);
+    }
+}


[cost: 0% used · $0.30 left]
```

</details>


---

<sub>4s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\specs\\progress.md.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\specs\progress.md`

<details>
<summary>78 lines</summary>

````
# Especificación — `GET /reports/progress`

## Qué

Un reporte con el avance de **cada** proyecto: cuántas tareas tiene, cuántas están terminadas y qué
porcentaje representan. Sirve para una pantalla de «cómo vamos» sin pedir las tareas proyecto por
proyecto.

```
GET /reports/progress
Authorization: Bearer <token>
```

## Respuesta 200

```json
[
  { "projectId": 1, "projectName": "Plataforma TaskFlow", "totalTasks": 5, "doneTasks": 1, "percentDone": 20.0 },
  { "projectId": 2, "projectName": "App Móvil",           "totalTasks": 4, "doneTasks": 1, "percentDone": 25.0 },
  { "projectId": 3, "projectName": "Migración Legacy",    "totalTasks": 0, "doneTasks": 0, "percentDone": 0.0 }
]
```

| Campo | Tipo | Qué es |
|---|---|---|
| `projectId` | número | el `id` del proyecto |
| `projectName` | texto | el `name` del proyecto |
| `totalTasks` | número | cuántas tareas tiene el proyecto |
| `doneTasks` | número | cuántas de esas están en `DONE` |
| `percentDone` | número decimal | `doneTasks` entre `totalTasks`, por 100, redondeado a **un decimal** |

## Reglas

1. Aparecen **todos** los proyectos, también los que no tienen tareas.
2. Proyecto sin tareas: `totalTasks` 0, `doneTasks` 0 y `percentDone` **`0.0`**. Nunca `NaN` ni un
   error por dividir entre cero.
3. El porcentaje se calcula en decimal **antes** de dividir (`doneTasks * 100.0 / totalTasks`) y se
   redondea a un decimal: 1 de 3 → `33.3`; 2 de 3 → `66.7`; 1 de 8 → `12.5`. Es la trampa `long/long`
   que ya documenta `ReportService.porcentajeCompletadas()`: con división entera, 1 de 4 da `0`.
4. Orden: por `projectId` ascendente, aunque el repositorio los devuelva en otro orden.
5. Seguridad: cualquier usuario autenticado puede pedirlo (sin token → `401`). No cambies
   `SecurityConfig`.

## Dónde

- DTO de salida nuevo en `com.taskflow.dto`:
  `public record ProjectProgressResponse(Long projectId, String projectName, long totalTasks, long doneTasks, double percentDone)`,
  con su Javadoc.
- Mapper: método nuevo `public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks, long doneTasks, double percentDone)`
  en `ProjectMapper`.
- Método nuevo en `ProjectService`: `public List<ProjectProgressResponse> progresoPorProyecto()`.
  `ProjectService` ya tiene los dos repositorios que hacen falta (`projectRepository` y
  `taskRepository`): usa `projectRepository.findAll()` y `taskRepository.findByProjectId(Long)`.
  **No agregues métodos a los repositorios.** La cuenta y el redondeo van aquí, no en el controller.
- Controller **nuevo** `ReportController` en `com.taskflow.controller`, con
  `@Tag(name = "Reports", description = …)`, `@GetMapping("/reports/progress")` y `@Operation` en
  español. Recibe `ProjectService` por constructor. Es un controller nuevo, así que ningún slice test
  existente lo conoce y no rompe nada.

## Tests que deben existir al terminar

Los dos en **clases nuevas**:

- **Unit** `src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java`, con `@Mock` de
  `ProjectRepository`, `TaskRepository` y `UserRepository` (los tres del constructor de
  `ProjectService`) e `@InjectMocks ProjectService`. Un caso con tres proyectos que el mock devuelve
  en orden `3, 1, 2`:
  - el 1 con 5 tareas y 1 `DONE` → `20.0`;
  - el 2 con 3 tareas y 1 `DONE` → `33.3` (prueba el redondeo);
  - el 3 sin tareas → `0.0`;
  - y la lista sale en orden `1, 2, 3`.
- **Slice** `src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java`, con
  `@WebMvcTest(ReportController.class)`, `@AutoConfigureMockMvc(addFilters = false)` y `@MockitoBean`
  de `ProjectService` y `JwtAuthenticationFilter`. Caso: `200` y cada campo del JSON de los dos
  primeros elementos que devuelve el mock (`$[0].projectId`, `$[0].percentDone`, `$[1].totalTasks`…).

## Resultado esperado con la semilla

Con la app recién arrancada con el perfil `h2` y el token de `ana`:

| Petición | Resultado |
|---|---|
| `GET /reports/progress` | `200` con los tres objetos del ejemplo de arriba, en ese orden |
| `PATCH /tasks/1/status` con `{"status": "DONE"}` y luego `GET /reports/progress` | el proyecto 1 pasa a `doneTasks` 2 y `percentDone` `40.0` (la tarea 1 tiene responsable, así que el PATCH responde 200) |
| `GET /reports/progress` sin token | `401` |

## Restricciones para el agente

- No modifiques, borres ni desactives ningún test existente.
- No toques archivos fuera de `ProjectProgressResponse.java` (nuevo), `ProjectMapper.java`,
  `ProjectService.java`, `ReportController.java` (nuevo) y las dos clases de test nuevas.
- Al terminar, `mvn -q test` tiene que pasar completo.

El pull request del proyecto final lleva además `semana3/`, `.github/skills/verificar-taskflow/casos-progress.ps1`
y una línea nueva en `verificar.ps1`. Esos archivos los agregas tú en el proceso (PF-2 a PF-7 de la guía),
no el agente: no cuentan contra esta restricción.


[cost: 0% used · $0.30 left]
````

</details>


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\controller\\ReportController.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\controller\ReportController.java`

<details>
<summary>25 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.ProjectProgressResponse;
import com.taskflow.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints HTTP de reportes. */
@RestController
@Tag(name = "Reports", description = "Reportes de avance de los proyectos.")
public class ReportController {

    private final ProjectService projectService;

    public ReportController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** GET /reports/progress — avance de todos los proyectos, ordenados por id. */
    @Operation(summary = "Obtiene el avance de todos los proyectos",
            description = "Devuelve el total de tareas, las terminadas y su porcentaje por proyecto.")
    @GetMapping("/reports/progress")
    public List<ProjectProgressResponse> getProgress() {
        return projectService.progresoPorProyecto();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\dto\\ProjectProgressResponse.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\dto\ProjectProgressResponse.java`

<details>
<summary>13 lines</summary>

```
package com.taskflow.dto;

/**
 * Respuesta de avance de un proyecto para GET /reports/progress.
 */
public record ProjectProgressResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        long doneTasks,
        double percentDone
) {
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\mapper\\ProjectMapper.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\mapper\ProjectMapper.java`

<details>
<summary>36 lines</summary>

```
package com.taskflow.mapper;

import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectProgressResponse;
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

    /** Mapea el avance calculado del proyecto a su DTO de salida. */
    public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks, long doneTasks,
                                                     double percentDone) {
        return new ProjectProgressResponse(proyecto.getId(), proyecto.getName(),
                totalTasks, doneTasks, percentDone);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\main\\java\\com\\taskflow\\service\\ProjectService.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\main\java\com\taskflow\service\ProjectService.java`

<details>
<summary>128 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectProgressResponse;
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
import java.util.Comparator;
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

    /** Calcula el avance de todos los proyectos, incluidos los que no tienen tareas. */
    public List<ProjectProgressResponse> progresoPorProyecto() {
        return projectRepository.findAll().stream()
                .sorted(Comparator.comparing(Project::getId))
                .map(proyecto -> {
                    List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
                    long totalTasks = tareas.size();
                    long doneTasks = tareas.stream()
                            .filter(tarea -> tarea.getStatus() == TaskStatus.DONE)
                            .count();
                    double percentDone = totalTasks == 0
                            ? 0.0
                            : Math.round((doneTasks * 100.0 / totalTasks) * 10.0) / 10.0;
                    return ProjectMapper.aProgreso(proyecto, totalTasks, doneTasks, percentDone);
                })
                .toList();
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

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\test\\java\\com\\taskflow\\slice\\ProgresoProyectosControllerTest.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\slice\ProgresoProyectosControllerTest.java`

<details>
<summary>46 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.ReportController;
import com.taskflow.dto.ProjectProgressResponse;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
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

/** Slice web de GET /reports/progress. */
@WebMvcTest(ReportController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProgresoProyectosControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void getProgress_devuelve200ConCadaCampoDeLosDosProyectos() throws Exception {
        when(projectService.progresoPorProyecto()).thenReturn(List.of(
                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3)));

        mockMvc.perform(get("/reports/progress"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(1))
                .andExpect(jsonPath("$[0].projectName").value("Plataforma TaskFlow"))
                .andExpect(jsonPath("$[0].totalTasks").value(5))
                .andExpect(jsonPath("$[0].doneTasks").value(1))
                .andExpect(jsonPath("$[0].percentDone").value(20.0))
                .andExpect(jsonPath("$[1].projectId").value(2))
                .andExpect(jsonPath("$[1].projectName").value("App Móvil"))
                .andExpect(jsonPath("$[1].totalTasks").value(3))
                .andExpect(jsonPath("$[1].doneTasks").value(1))
                .andExpect(jsonPath("$[1].percentDone").value(33.3));
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\Enrique\\taskflow-copilot-PunishedHeinrich\\src\\test\\java\\com\\taskflow\\unit\\ProgresoProyectosServiceTest.java.**

`C:\Users\Enrique\taskflow-copilot-PunishedHeinrich\src\test\java\com\taskflow\unit\ProgresoProyectosServiceTest.java`

<details>
<summary>58 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.dto.ProjectProgressResponse;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/** Unit del cálculo de avance de proyectos, sin contexto Spring. */
@ExtendWith(MockitoExtension.class)
class ProgresoProyectosServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService service;

    @Test
    void progresoPorProyecto_cuentaRedondeaYOrdena() throws TaskValidationException {
        Project proyecto1 = new Project(1L, "Plataforma TaskFlow", "d", 1L, null);
        Project proyecto2 = new Project(2L, "App Móvil", "d", 1L, null);
        Project proyecto3 = new Project(3L, "Migración Legacy", "d", 1L, null);
        when(projectRepository.findAll()).thenReturn(List.of(proyecto3, proyecto1, proyecto2));
        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(
                tarea(1L, 1L, TaskStatus.DONE),
                tarea(2L, 1L, TaskStatus.TODO),
                tarea(3L, 1L, TaskStatus.TODO),
                tarea(4L, 1L, TaskStatus.IN_PROGRESS),
                tarea(5L, 1L, TaskStatus.TODO)));
        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
                tarea(6L, 2L, TaskStatus.DONE),
                tarea(7L, 2L, TaskStatus.TODO),
                tarea(8L, 2L, TaskStatus.IN_PROGRESS)));
        when(taskRepository.findByProjectId(3L)).thenReturn(List.of());

        assertEquals(List.of(
                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3),
                new ProjectProgressResponse(3L, "Migración Legacy", 0, 0, 0.0)),
                service.progresoPorProyecto());
    }

    private Task tarea(Long id, Long projectId, TaskStatus status) throws TaskValidationException {
        return new Task(id, "Tarea " + id, "d", status, Priority.MED, projectId, 1L, null);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>15s</sub>

### `rg`

**authorizeHttpRequests|anyRequest\\(|requestMatchers|SecurityFilterChain**

`"authorizeHttpRequests|anyRequest\(|requestMatchers|SecurityFilterChain" in **/*.java (src\main\java\com\taskflow)`

<details>
<summary>72 matches</summary>

```
[grep content: 62 matches across 2 file(s) under C:/Users/Enrique/taskflow-copilot-PunishedHeinrich/src/main/java/com/taskflow; delimited groups]

config/SecurityConfig.java (61 match(es)):
  21- import org.springframework.security.crypto.password.PasswordEncoder;
  22- import org.springframework.security.web.AuthenticationEntryPoint;
  23- import org.springframework.security.web.access.AccessDeniedHandler;
  24: import org.springframework.security.web.SecurityFilterChain;
  25- import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
  26- 
  27- /**
  28-  * SecurityConfig — la configuración de seguridad de la API. Reemplaza CADA default de
  29-  * spring-boot-starter-security:
  30:  *   - la SecurityFilterChain por defecto -> nuestra chain con lambda DSL (moderna: el
  31-  *     WebSecurityConfigurerAdapter MURIÓ en Spring Security 6, los tutoriales viejos no compilan);
  32-  *   - el usuario en memoria -> la tabla users (vía JpaUserDetailsService);
  33-  *   - Basic Auth -> JWT stateless (nuestro JwtAuthenticationFilter).
  47-     }
  48- 
  49-     /**
  50:      * La SecurityFilterChain. ORDEN de los matchers: de lo específico a lo general, y
  51:      * anyRequest().authenticated() SIEMPRE al final (declararlo antes de un permitAll ->
  52-      * IllegalStateException y la app NI ARRANCA).
  53-      */
  54-     @Bean
  55:     public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
  56-         http
  57-                 // CSRF deshabilitado: protege apps con SESIÓN/cookies (un atacante forja requests que
  58-                 // viajan con tu cookie). Con token en header no hay cookie que forjar. En una app
  61-                 // CORS ANTES que todo lo demas: sin esto, un frontend servido en otro origen
  62-                 // (localhost:5173, :3000, :4200...) ni siquiera llega. El navegador manda primero
  63-                 // un OPTIONS de preflight, ese OPTIONS no lleva token, cae en
  64:                 // anyRequest().authenticated() -> 401, y el navegador cancela la peticion real.
  65-                 // El sintoma que ve quien programa el front es un error de CORS que no menciona
  66-                 // autenticacion por ningun lado. Con .cors(), Spring Security atiende el preflight
  67-                 // ANTES de la cadena de autenticacion.
  68-                 .cors(cors -> cors.configurationSource(corsConfigurationSource()))
  69:                 .authorizeHttpRequests(auth -> auth
  70-                         // ERROR primero, y no es un detalle: cuando Spring no encuentra un handler
  71-                         // responde 404 y REENVIA a /error. Ese reenvio vuelve a pasar por esta cadena,
  72-                         // /error no estaba permitido, y el resultado era un 401 "No autenticado" para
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

controller/InfoController.java (1 match(es)):
  19-  * externa. Cambiarla es metadato de versión, no una feature.
  20-  *
  21-  * OJO seguridad: sin la línea permitAll("/info") en SecurityConfig, este endpoint hereda
  22:  * anyRequest().authenticated() y responde 401 sin token — el curl del deploy fallaría. El test de
  23-  * integración (200 SIN token) atrapa justo ese olvido.
  24-  */
  25- @RestController

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>15s</sub>

### `rg`

**porcentajeCompletadas|class ReportService|@GetMapping\\("/reports**

`"porcentajeCompletadas|class ReportService|@GetMapping\("/reports" in **/*.java (src\main\java)`

<details>
<summary>25 matches</summary>

```
[grep content: 3 matches across 2 file(s) under C:/Users/Enrique/taskflow-copilot-PunishedHeinrich/src/main/java/com/taskflow; delimited groups]

service/ReportService.java (2 match(es)):
  28-  * programar contra el contrato.
  29-  */
  30- @Service
  31: public class ReportService {
  32- 
  33-     private final TaskRepository repo;
  34- 
  85-      * % completadas: DONE respecto al total.
  86-      * derived: contar en la BD (countByStatus/count), no traer todo para contarlo; ojo con la trampa long/long (* 100.0).
  87-      */
  88:     public double porcentajeCompletadas() {
  89-         long total = repo.count();
  90-         if (total == 0) {
  91-             return 0.0;                                  // evita 0/0 = NaN

controller/ReportController.java (1 match(es)):
  23-     /** GET /reports/progress — avance de todos los proyectos, ordenados por id. */
  24-     @Operation(summary = "Obtiene el avance de todos los proyectos",
  25-             description = "Devuelve el total de tareas, las terminadas y su porcentaje por proyecto.")
  26:     @GetMapping("/reports/progress")
  27-     public List<ProjectProgressResponse> getProgress() {
  28-         return projectService.progresoPorProyecto();
  29-     }

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>15s</sub>

### `rg`

**reports/progress|ProjectProgressResponse|ProgresoProyectos**

`"reports/progress|ProjectProgressResponse|ProgresoProyectos" in **/*.java (src\test)`

<details>
<summary>30 matches</summary>

```
[grep content: 11 matches across 2 file(s) under C:/Users/Enrique/taskflow-copilot-PunishedHeinrich/src/test/java/com/taskflow; delimited groups]

unit/ProgresoProyectosServiceTest.java (5 match(es)):
  2- 
  3: import com.taskflow.dto.ProjectProgressResponse;
  4- import com.taskflow.exception.TaskValidationException;
  25- @ExtendWith(MockitoExtension.class)
  26: class ProgresoProyectosServiceTest {
  27- 
  58-         assertEquals(List.of(
  59:                 new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
  60:                 new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3),
  61:                 new ProjectProgressResponse(3L, "Migración Legacy", 0, 0, 0.0)),
  62-                 service.progresoPorProyecto());

slice/ProgresoProyectosControllerTest.java (6 match(es)):
  3- import com.taskflow.controller.ReportController;
  4: import com.taskflow.dto.ProjectProgressResponse;
  5- import com.taskflow.security.JwtAuthenticationFilter;
  20- 
  21: /** Slice web de GET /reports/progress. */
  22- @WebMvcTest(ReportController.class)
  23- @AutoConfigureMockMvc(addFilters = false)
  24: class ProgresoProyectosControllerTest {
  25- 
  37-         when(projectService.progresoPorProyecto()).thenReturn(List.of(
  38:                 new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
  39:                 new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3)));
  40- 
  41:         mockMvc.perform(get("/reports/progress"))
  42-                 .andExpect(status().isOk())

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>27s</sub>

### Copilot

| # | Gravedad | Archivo:línea | Punto de la checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Sugerencia | `ProgresoProyectosControllerTest.java:23,41` | 7. Tests | El slice desactiva los filtros y simula el servicio; no prueba la autenticación ni la respuesta después del `PATCH` indicada en la especificación. | Añadir una prueba de seguridad y una comprobación de avance tras actualizar una tarea, si esos escenarios deben quedar cubiertos por tests automatizados. |

El alcance coincide con los archivos permitidos; no se modifican tests existentes. El contrato, el cálculo y el orden coinciden con la especificación. La ruta sí queda protegida por la regla existente `anyRequest().authenticated()` en `SecurityConfig`.

**Casos sin test:** `401` sin token; respuesta contra los datos reales de la semilla; cambiar la tarea 1 a `DONE` y comprobar que el avance pasa a `2` tareas terminadas y `40.0%`.

Veredicto: APROBADO

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
