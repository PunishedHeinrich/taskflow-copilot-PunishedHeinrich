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
