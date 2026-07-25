Feature: Gestion de citas del taller mecanico

  Scenario: Registro exitoso de un mantenimiento ligero con otro mecanico
    Given un mecanico ocupado con una cita programada de 10:00 a 12:00
    And otro mecanico disponible para mantenimiento ligero
    When se agenda un mantenimiento ligero para la placa "ALV-919" con el mecanico disponible a las 10:00
    Then la cita queda en estado "PROGRAMADA"
    And se notifica el agendamiento

  Scenario: Intento de agendar con el mecanico ocupado a las 11:00
    Given un mecanico ocupado con una cita programada de 10:00 a 12:00
    When se intenta agendar un mantenimiento ligero con el mecanico ocupado a las 11:00
    Then se rechaza con un horario ocupado

  Scenario: Intento de agendar con el mecanico ocupado a las 12:00
    Given un mecanico ocupado con una cita programada de 10:00 a 12:00
    When se intenta agendar un mantenimiento ligero con el mecanico ocupado a las 12:00
    Then la cita queda en estado "PROGRAMADA"