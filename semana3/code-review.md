🟡 Changes recommended
La carga de casos-progress.ps1 sustituye la de casos-search.ps1 en lugar de complementarla, por lo que las seis comprobaciones existentes de /tasks/search dejan de ejecutarse aunque el endpoint sigue existiendo.

1 open issue
Medium severity Se desactivan las comprobaciones existentes de /tasks/search · New
What changed in this PR
Añade a TaskFlow API el reporte GET /reports/progress, integrado con el servicio y el mapper de proyectos.

Cambios:

Calcula totales, tareas terminadas y porcentaje por proyecto, incluidos los proyectos sin tareas.
Añade pruebas unitarias, de controlador y comprobaciones REST.
Documenta la especificación y actualiza las evidencias del proyecto final.
Archivo	Descripción
src/​test/​java/​com/​taskflow/​unit/​ProgresoProyectosServiceTest.java	Comprueba conteos, redondeo y orden.
src/​test/​java/​com/​taskflow/​slice/​ProgresoProyectosControllerTest.java	Comprueba respuesta HTTP y campos JSON.
src/​main/​java/​com/​taskflow/​service/​ProjectService.java	Calcula el avance por proyecto.
src/​main/​java/​com/​taskflow/​mapper/​ProjectMapper.java	Convierte el avance al DTO.
src/​main/​java/​com/​taskflow/​dto/​ProjectProgressResponse.java	Define la respuesta del reporte.
src/​main/​java/​com/​taskflow/​controller/​ReportController.java	Expone la nueva ruta.
specs/​progress.md	Define contrato y escenarios esperados.
semana3/​sesion-implementacion.md	Actualiza el registro de implementación.
semana3/​revision.md	Actualiza el registro de revisión.
semana3/​proyecto-final.diff	Recoge los cambios del reporte.
semana3/​creditos.txt	Añade registros de consumo.
.github/​skills/​verificar-taskflow/​verificar.ps1	Cambia la carga de casos a progreso.
.github/​skills/​verificar-taskflow/​casos-progress.ps1	Comprueba semilla, actualización y autenticación.

Se desactivan las comprobaciones existentes de /tasks/search
Al sustituir esta carga, las seis comprobaciones existentes de /tasks/search dejan de ejecutarse: casos-search.ps1 ya no tiene ningún punto de entrada, aunque el endpoint sigue existiendo. Conserva su carga y añade después casos-progress.ps1, para incorporar el reporte sin desactivar las verificaciones anteriores.

Suggested changeset 1 (1)
.github/skills/verificar-taskflow/verificar.ps1
Original file line number	Diff line number	Diff line change
         $r = Pedir '/projects/1/summary'
         Informar 'GET /projects/1/summary sin token responde 401' "HTTP $($r.Codigo)" 'HTTP 401'
         . (Join-Path $PSScriptRoot 'casos-search.ps1')
         . (Join-Path $PSScriptRoot 'casos-progress.ps1')
     }
 }
