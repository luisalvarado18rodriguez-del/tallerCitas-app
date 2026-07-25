package edu.pe.cibertec.taller.bdd;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import edu.pe.cibertec.taller.excepcion.HorarioOcupadoException;
import edu.pe.cibertec.taller.modelo.Cita;
import edu.pe.cibertec.taller.modelo.EstadoCita;
import edu.pe.cibertec.taller.modelo.Mecanico;
import edu.pe.cibertec.taller.modelo.TipoServicio;
import edu.pe.cibertec.taller.repositorio.RepositorioCitas;
import edu.pe.cibertec.taller.repositorio.RepositorioMecanicos;
import edu.pe.cibertec.taller.servicio.impl.ServicioCitasImpl;
import edu.pe.cibertec.taller.util.ProveedorFechaHora;
import edu.pe.cibertec.taller.util.ServicioNotificaciones;
import io.cucumber.java.Before;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import edu.pe.cibertec.taller.servicio.ServicioCitas;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class GestionCitasSteps {

    private static final int dia = 14;

    private RepositorioMecanicos repositorioMecanicos;
    private RepositorioCitas repositorioCitas;
    private ProveedorFechaHora proveedorFechaHora;
    private ServicioNotificaciones servicioNotificaciones;
    private ServicioCitas servicioCitas;

    private Cita resultado;
    private RuntimeException error;

    @Before
    public void inicializar() {
        repositorioMecanicos = mock(RepositorioMecanicos.class);
        repositorioCitas = mock(RepositorioCitas.class);
        proveedorFechaHora = mock(ProveedorFechaHora.class);
        servicioNotificaciones = mock(ServicioNotificaciones.class);
        servicioCitas = new ServicioCitasImpl(repositorioMecanicos, repositorioCitas,
                proveedorFechaHora, servicioNotificaciones);
        when(proveedorFechaHora.ahora()).thenReturn(LocalDateTime.of(2026, 9, dia - 1, 8, 0));
    }

    @Given("un mecanico ocupado con una cita programada de 10:00 a 12:00")
    public void mecanicoOcupado() {
        LocalDateTime zafiroInicio = LocalDateTime.of(2026, 9, dia, 10, 0);
        Mecanico ocupado = new Mecanico(1L, "Luis Alonso Alvarado Rodriguez", TipoServicio.MANTENIMIENTO_LIGERO);
        when(repositorioMecanicos.findById(1L)).thenReturn(Optional.of(ocupado));

        Cita citaExistente = new Cita(10L, ocupado, "OCU-000", TipoServicio.MANTENIMIENTO_LIGERO,
                zafiroInicio, 2, EstadoCita.PROGRAMADA);
        when(repositorioCitas.findByMecanicoIdAndEstado(1L, EstadoCita.PROGRAMADA)).thenReturn(List.of(citaExistente));
    }

    @And("otro mecanico disponible para mantenimiento ligero")
    public void mecanicoLibre() {
        Mecanico libre = new Mecanico(2L, "Otro Mecanico", TipoServicio.MANTENIMIENTO_LIGERO);
        when(repositorioMecanicos.findById(2L)).thenReturn(Optional.of(libre));
        when(repositorioCitas.findByMecanicoIdAndEstado(2L, EstadoCita.PROGRAMADA)).thenReturn(List.of());
        when(repositorioCitas.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @When("se agenda un mantenimiento ligero para la placa {string} con el mecanico disponible a las {int}:00")
    public void agendarConLibre(String placaVehiculo, int hora) {
        resultado = servicioCitas.agendarCita(2L, placaVehiculo, TipoServicio.MANTENIMIENTO_LIGERO,
                LocalDateTime.of(2026, 9, dia, hora, 0));
    }

    @When("se intenta agendar un mantenimiento ligero con el mecanico ocupado a las {int}:00")
    public void agendarConOcupado(int hora) {
        when(repositorioCitas.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));
        try {
            resultado = servicioCitas.agendarCita(1L, "ALV-919", TipoServicio.MANTENIMIENTO_LIGERO,
                    LocalDateTime.of(2026, 9, dia, hora, 0));
        } catch (RuntimeException e) {
            error = e;
        }
    }

    @Then("la cita queda en estado {string}")
    public void citaEnEstado(String estadoEsperado) {
        assertEquals(EstadoCita.valueOf(estadoEsperado), resultado.getEstado());
    }

    @And("se notifica el agendamiento")
    public void seNotifica() {
        verify(servicioNotificaciones, times(1)).notificarCitaAgendada(any(Cita.class));
    }

    @Then("se rechaza con un horario ocupado")
    public void rechazoPorOcupado() {
        assertNotNull(error);
        assertEquals(HorarioOcupadoException.class, error.getClass());
    }
}


















