package pe.edu.solidaridad.citas;

import jakarta.validation.constraints.Positive;
import org.flowable.engine.ProcessEngine;
import org.flowable.engine.RuntimeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class RegistroOrquestadoController {

    private final RuntimeService procesos;

    RegistroOrquestadoController(ProcessEngine motor) {
        procesos = motor.getRuntimeService();
    }

    @PostMapping(value = "/api/v1/pacientes", consumes = {"application/json", "application/*+json"})
    ResponseEntity<byte[]> registrarPaciente(@RequestBody byte[] cuerpo, @AuthenticationPrincipal Jwt usuario) {
        return ejecutar("solicitudRegistroPaciente", new EjecutarRegistro.Solicitud(0, cuerpo, usuario.getTokenValue()),
                "No se pudo confirmar el registro. Busca el DNI antes de volver a intentarlo.");
    }

    @PostMapping(value = "/api/v1/historias/paciente/{pacienteId}/consultas",
            consumes = {"application/json", "application/*+json"})
    ResponseEntity<byte[]> registrarConsulta(@PathVariable("pacienteId") @Positive long pacienteId,
            @RequestBody byte[] cuerpo, @AuthenticationPrincipal Jwt usuario) {
        return ejecutar("solicitudRegistroConsulta",
                new EjecutarRegistro.Solicitud(pacienteId, cuerpo, usuario.getTokenValue()),
                "No se pudo confirmar la consulta. Actualiza la historia clínica antes de volver a intentarlo.");
    }

    private ResponseEntity<byte[]> ejecutar(String modelo, EjecutarRegistro.Solicitud solicitud, String error) {
        procesos.createProcessInstanceBuilder().processDefinitionKey(modelo)
                .transientVariable(EjecutarRegistro.VARIABLE, solicitud)
                .start();
        if (solicitud.respuesta == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, error);
        }
        return solicitud.respuesta;
    }
}
