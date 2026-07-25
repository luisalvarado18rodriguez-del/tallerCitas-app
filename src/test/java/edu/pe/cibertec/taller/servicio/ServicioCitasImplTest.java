package edu.pe.cibertec.taller.servicio;

import edu.pe.cibertec.taller.excepcion.EspecialidadIncorrectaException;
import edu.pe.cibertec.taller.excepcion.HorarioNoPermitidoException;
import edu.pe.cibertec.taller.excepcion.MecanicoNoEncontradoException;
import edu.pe.cibertec.taller.modelo.*;
import edu.pe.cibertec.taller.repositorio.RepositorioCitas;
import edu.pe.cibertec.taller.repositorio.RepositorioMecanicos;
import edu.pe.cibertec.taller.servicio.impl.ServicioCitasImpl;
import edu.pe.cibertec.taller.util.ProveedorFechaHora;
import edu.pe.cibertec.taller.util.ServicioNotificaciones;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import edu.pe.cibertec.taller.excepcion.CitaNoCancelableException;
import edu.pe.cibertec.taller.modelo.ResultadoCancelacion;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicioCitasImplTest {
    private static final int dia=14;
    private static final String placa= "ALV-919";

	@Mock
	private RepositorioMecanicos repositorioMecanicos;

	@Mock
	private RepositorioCitas repositorioCitas;

	@Mock
	private ProveedorFechaHora proveedorFechaHora;

	@Mock
	private ServicioNotificaciones servicioNotificaciones;

	private ServicioCitasImpl servicioCitas;

	@BeforeEach
	void inicializar() {
		servicioCitas = new ServicioCitasImpl(repositorioMecanicos, repositorioCitas,
				proveedorFechaHora, servicioNotificaciones);
		// TODO: crear aqui los datos comunes que necesiten los tests
	}

	@Test
	@DisplayName("Agendar una cita valida la guarda, notifica y la retorna en estado PROGRAMADA")
	void agendarCitaExitosa() {
		// Arrange
		// TODO

        Long idMecanico= 1L;
        Mecanico zafiro= new Mecanico(idMecanico,"Luis Alonso Alvarado Rodriguez,", TipoServicio.CAMBIO_ACEITE);
        LocalDateTime fechacita= LocalDateTime.of(2026, 9, dia, 10,0);

        when(repositorioMecanicos.findById(idMecanico)).thenReturn(Optional.of(zafiro));
        when(proveedorFechaHora.ahora()).thenReturn(LocalDateTime.of(2026,9,dia-1,8,0));
        when(repositorioCitas.findByMecanicoIdAndEstado(idMecanico, EstadoCita.PROGRAMADA)).thenReturn(List.of());
        when(repositorioCitas.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));
		// Act
		// TODO
        Cita resultado = servicioCitas.agendarCita(idMecanico,placa,TipoServicio.CAMBIO_ACEITE,fechacita);

		// Assert
		assertEquals(EstadoCita.PROGRAMADA, resultado.getEstado());
        assertEquals(1,resultado.getDuracionHoras());
        verify(repositorioCitas).save(any(Cita.class));
        verify(servicioNotificaciones,times(1)).notificarCitaAgendada(any(Cita.class));

	}

	@Test
	@DisplayName("Agendar con un mecanico inexistente lanza MecanicoNoEncontradoException")
	void agendarConMecanicoInexistente() {
		// Arrange
        Long idMecanicoInexistente = 99L;
        when(repositorioMecanicos.findById(idMecanicoInexistente)).thenReturn(Optional.empty());


        // Act y Assert
        assertThrows(MecanicoNoEncontradoException.class, () ->
                servicioCitas.agendarCita(idMecanicoInexistente, placa, TipoServicio.CAMBIO_ACEITE,
                        LocalDateTime.of(2026, 9, dia, 10, 0)));

        verify(repositorioCitas, never()).save(any(Cita.class));
	}

	@Test
	@DisplayName("Agendar cuando la especialidad no coincide lanza EspecialidadIncorrectaException")
	void agendarConEspecialidadIncorrecta() {
        // Arrange
        Long idMecanico = 2L;
        Mecanico zafiroMecanico = new Mecanico(idMecanico, "Luis Alonso Alvarado Rodriguez", TipoServicio.CAMBIO_ACEITE);
        when(repositorioMecanicos.findById(idMecanico)).thenReturn(Optional.of(zafiroMecanico));

        // Act y Assert
        assertThrows(EspecialidadIncorrectaException.class, () ->
                servicioCitas.agendarCita(idMecanico, placa, TipoServicio.REPARACION_MOTOR,
                        LocalDateTime.of(2026, 9, dia, 10, 0)));

        verify(repositorioCitas, never()).save(any(Cita.class));
	}

	@Test
	@DisplayName("El horario de los servicios pesados solo permite iniciar entre las 08:00 y las 12:00")
	void agendarServicioPesadoEnLaTarde() {
        // Arrange
        Long idMecanico = 3L;
        Mecanico zafiroMecanico = new Mecanico(idMecanico, "Luis Alonso Alvarado Rodriguez", TipoServicio.REPARACION_MOTOR);
        when(repositorioMecanicos.findById(idMecanico)).thenReturn(Optional.of(zafiroMecanico));
        when(proveedorFechaHora.ahora()).thenReturn(LocalDateTime.of(2026, 9, dia - 1, 8, 0));
        when(repositorioCitas.findByMecanicoIdAndEstado(idMecanico, EstadoCita.PROGRAMADA)).thenReturn(List.of());
        when(repositorioCitas.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act y Assert: a las 07:00 se rechaza
        assertThrows(HorarioNoPermitidoException.class, () ->
                servicioCitas.agendarCita(idMecanico, placa, TipoServicio.REPARACION_MOTOR,
                        LocalDateTime.of(2026, 9, dia, 7, 0)));

        // Act y Assert: a las 08:00 se acepta
        Cita resultado08 = servicioCitas.agendarCita(idMecanico, placa, TipoServicio.REPARACION_MOTOR,
                LocalDateTime.of(2026, 9, dia, 8, 0));
        assertEquals(EstadoCita.PROGRAMADA, resultado08.getEstado());

        // Act y Assert: a las 11:00 se acepta
        Cita resultado11 = servicioCitas.agendarCita(idMecanico, placa, TipoServicio.REPARACION_MOTOR,
                LocalDateTime.of(2026, 9, dia, 11, 0));
        assertEquals(EstadoCita.PROGRAMADA, resultado11.getEstado());

        // Act y Assert: a las 12:00 se rechaza
        assertThrows(HorarioNoPermitidoException.class, () ->
                servicioCitas.agendarCita(idMecanico, placa, TipoServicio.REPARACION_MOTOR,
                        LocalDateTime.of(2026, 9, dia, 12, 0)));
	}

	@Test
	@DisplayName("Un servicio pesado a las 08:00 se acepta y se guarda")
	void agendarServicioPesadoEnLaManana() {
        // Arrange
        Long idMecanico = 3L;
        Mecanico zafiroMecanico = new Mecanico(idMecanico, "Luis Alonso Alvarado Rodriguez", TipoServicio.REPARACION_MOTOR);
        when(repositorioMecanicos.findById(idMecanico)).thenReturn(Optional.of(zafiroMecanico));
        when(proveedorFechaHora.ahora()).thenReturn(LocalDateTime.of(2026, 9, dia - 1, 8, 0));
        when(repositorioCitas.findByMecanicoIdAndEstado(idMecanico, EstadoCita.PROGRAMADA)).thenReturn(List.of());
        when(repositorioCitas.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        Cita resultado = servicioCitas.agendarCita(idMecanico, placa, TipoServicio.REPARACION_MOTOR,
                LocalDateTime.of(2026, 9, dia, 8, 0));

        // Assert
        assertEquals(EstadoCita.PROGRAMADA, resultado.getEstado());
	}

	@Test
	@DisplayName("Un servicio pesado a las 12:00 se rechaza con HorarioNoPermitidoException")
	void agendarConFechaEnElPasado() {
        // Arrange
        Long idMecanico = 3L;
        Mecanico zafiroMecanico = new Mecanico(idMecanico, "Luis Alonso Alvarado Rodriguez", TipoServicio.REPARACION_MOTOR);
        when(repositorioMecanicos.findById(idMecanico)).thenReturn(Optional.of(zafiroMecanico));

        // Act y Assert
        assertThrows(HorarioNoPermitidoException.class, () ->
                servicioCitas.agendarCita(idMecanico, placa, TipoServicio.REPARACION_MOTOR,
                        LocalDateTime.of(2026, 9, dia, 12, 0)));
	}

	@Test
	@DisplayName("Agendar sobre una cita ya programada se rechaza con HorarioOcupadoException")
	void agendarConSuperposicion() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Una cita que empieza justo cuando termina otra se acepta")
	void agendarCitaContigua() {
		// Arrange
		// TODO: una cita existente que termina a las 10:00 y la nueva que empieza a las 10:00

		// Act
		// TODO

		// Assert
		// TODO
	}

	@Test
	@DisplayName("Cancelar con 24 horas o mas de anticipacion no genera penalidad")
	void cancelarConAnticipacionSuficiente() {
        // Arrange
        Long idCita = 1L;
        LocalDateTime fechaCita = LocalDateTime.of(2026, 9, dia, 10, 0);
        Cita zafiroCita = new Cita(idCita, null, placa, TipoServicio.CAMBIO_ACEITE, fechaCita, 1, EstadoCita.PROGRAMADA);
        when(repositorioCitas.findById(idCita)).thenReturn(Optional.of(zafiroCita));
        when(proveedorFechaHora.ahora()).thenReturn(fechaCita.minusHours(24));

        // Act
        ResultadoCancelacion resultado = servicioCitas.cancelarCita(idCita);

        // Assert
        assertEquals(0.0, resultado.getMontoPenalidad());
        assertEquals(EstadoCita.CANCELADA, zafiroCita.getEstado());
        verify(servicioNotificaciones, times(1)).notificarCitaCancelada(any(Cita.class));
    }

	@Test
	@DisplayName("Cancelar con menos de 24 horas aplica una penalidad de 50.00")
	void cancelarConAvisoTardio() {
        // Arrange
        Long idCita = 1L;
        LocalDateTime fechaCita = LocalDateTime.of(2026, 9, dia, 10, 0);
        Cita cita = new Cita(idCita, null, placa, TipoServicio.CAMBIO_ACEITE, fechaCita, 1, EstadoCita.PROGRAMADA);
        when(repositorioCitas.findById(idCita)).thenReturn(Optional.of(cita));
        when(proveedorFechaHora.ahora()).thenReturn(fechaCita.minusHours(2));

        // Act
        ResultadoCancelacion resultado = servicioCitas.cancelarCita(idCita);

        // Assert
        assertEquals(50.0, resultado.getMontoPenalidad());
	}

	@Test
	@DisplayName("Cancelar una cita inexistente lanza CitaNoEncontradaException")
	void cancelarCitaInexistente() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Cancelar una cita que ya fue cancelada lanza CitaNoCancelableException")
	void cancelarCitaYaCancelada() {
        // Arrange
        Long idCita = 1L;
        LocalDateTime fechaCita = LocalDateTime.of(2026, 9, dia, 10, 0);
        Cita cita = new Cita(idCita, null, placa, TipoServicio.CAMBIO_ACEITE, fechaCita, 1, EstadoCita.ATENDIDA);
        when(repositorioCitas.findById(idCita)).thenReturn(Optional.of(cita));

        // Act y Assert
        assertThrows(CitaNoCancelableException.class, () -> servicioCitas.cancelarCita(idCita));
        verify(repositorioCitas, never()).save(any(Cita.class));
	}

	@Test
	@DisplayName("Buscar mecanico disponible retorna el primero sin citas superpuestas")
	void buscarMecanicoDisponibleRetornaPrimeroLibre() {
		// Arrange
		// TODO: dos mecanicos de la misma especialidad, el primero ocupado

		// Act
		// TODO

		// Assert
		// TODO
	}

	@Test
	@DisplayName("Buscar mecanico cuando ninguno esta libre lanza SinDisponibilidadException")
	void buscarMecanicoSinDisponibilidad() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}
}
