# Proyecto final · Semana 3 · GitHub Copilot



**Alumno:** `Luis Enrique Sánchez Amaya` · **Usuario de GitHub:** `PunishedHeinrich`

## 1. Qué construí



| | Feature | Especificación |
|---|---|---|
| [x] | `GET /tasks/search?q=` — buscar tareas por título | [`specs/search.md`](../specs/search.md) |
| [x] | `GET /reports/progress` — avance por proyecto | [`specs/progress.md`](../specs/progress.md) |

## 2. El pull request

- **URL del PR (mergeado):** `https://github.com/PunishedHeinrich/taskflow-copilot-PunishedHeinrich/pull/5`
- **Commit del merge en `main`:** `7baffb0 ec88533 (HEAD -> main, origin/main, origin/HEAD) Merge pull request #5 from PunishedHeinrich/feature/search`
- **Comentarios de Copilot code review:** `0`

- **URL del PR (mergeado):** `https://github.com/PunishedHeinrich/taskflow-copilot-PunishedHeinrich/pull/6`
- **Commit del merge en `main`:** `fdfe6cc 49ee26a (HEAD -> main, origin/main, origin/HEAD) Merge pull request #6 from PunishedHeinrich/feature/search`
- **Comentarios de Copilot code review:** `1`

## 3. Cómo lo hice


| Paso | Qué hice | Evidencia |
|---|---|---|
| Rama y spec | `git switch -c feature/search` y copié la spec a `specs/` | `git log --oneline main..feature/search` (antes del merge) |
| Implementación | `copilot -p "/crear-endpoint-taskflow …"` con `gpt-6-luna` | `semana3/sesion-implementacion.md` (tiene la línea `Skill "crear-endpoint-taskflow" loaded successfully`) |
| Revisión | agente `revisor` sobre `semana3/proyecto-final.diff` | `semana3/revision.md` (termina con `Veredicto: PASÓ`) |
| Tests | `mvn test` en verde | `84` |
| Comprobación REST | `verificar.ps1` con `casos-search.ps1` | sección 5 de este documento |
| Code review | Copilot en el PR | la pestaña *Files changed* del PR |

| Paso | Qué hice | Evidencia |
|---|---|---|
| Rama y spec | `git switch -c feature/progress` y copié la spec a `specs/` | `git log --oneline main..feature/progress` (antes del merge) |
| Implementación | `copilot -p "/crear-endpoint-taskflow …"` con `gpt-6-luna` | `semana3/sesion-implementacion.md` (tiene la línea `Skill "crear-endpoint-taskflow" loaded successfully`) |
| Revisión | agente `revisor` sobre `semana3/proyecto-final.diff` | `semana3/revision.md` (termina con `Veredicto: PASÓ`) |
| Tests | `mvn test` en verde | `86` |
| Comprobación REST | `verificar.ps1` con `casos-progress.ps1` | sección 5 de este documento |
| Code review | Copilot en el PR | la pestaña *Files changed* del PR |


## 4. Qué hizo el agente y qué corregí yo



| # | Qué hizo mal el agente (archivo) | Quién lo detectó | Cómo quedó corregido |
|---|---|---|---|
| 1 | `No detectó nada en el review` | `yo` | `es normal` |

| # | Qué hizo mal el agente (archivo) | Quién lo detectó | Cómo quedó corregido |
|---|---|---|---|
| 2 | `Detectó que el test de este feature sustituyó al del primer feat` | `Copilot` | `Se integraron ambos` |

**Lo que el agente hizo bien a la primera** (una o dos líneas): `No ha alucinado, no dio ningún falso positivo`

## 5. Comprobaciones REST



```text
URL de la app: http://127.0.0.1:8080
Empaquetando con Maven (mvn -q package -DskipTests), tarda unos segundos...
App arrancando (PID 16012). Esperando a que /info responda...
App lista en 5 s.
[OK]    GET /tasks/overdue devuelve solo la tarea 7
[OK]    GET /tasks/unassigned devuelve las tareas 4 y 6
[OK]    GET /projects/1/summary
[OK]    GET /projects/2/summary
[OK]    GET /projects/3/summary
[OK]    GET /projects/99/summary responde 404
[OK]    GET /projects/1/summary sin token responde 401
[OK]    GET /tasks/search?q=api devuelve 9 y 5, en ese orden
[OK]    GET /tasks/search?q=API devuelve lo mismo (no distingue mayúsculas)
[OK]    GET /tasks/search?q=zzz devuelve 200 con []
[OK]    GET /tasks/search?q=(espacios) responde 400 con el mensaje de la spec
[OK]    GET /tasks/search sin q responde 400 con el mensaje de la spec
[OK]    GET /tasks/search sin token responde 401
[OK]    GET /reports/progress devuelve los 3 proyectos con la semilla
[OK]    El proyecto 1 se llama «Plataforma TaskFlow»
[OK]    Tras pasar la tarea 1 a DONE, el proyecto 1 queda en 2/5 = 40
[OK]    GET /reports/progress sin token responde 401
App detenida (PID 16012).
[OK]    App apagada: el puerto 8080 ya no responde
RESULTADO: 18/18 OK
```

## 6. Créditos de la semana



| Qué | AI credits |
|---|---|
| Usados en diciembre según github.com (incluye semanas anteriores si usaste Copilot antes) | `511` |
| Implementación con la skill (`AI Credits` del PF-2) | `13.5` |
| Revisión del `revisor` (`AI Credits` del PF-3) | `0.4` |
| Correcciones del PF-4 y del PF-6, si hubo (`AI Credits`) | `0.42` |
