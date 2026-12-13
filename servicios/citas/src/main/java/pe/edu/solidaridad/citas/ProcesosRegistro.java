package pe.edu.solidaridad.citas;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.flowable.engine.ProcessEngine;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.solidaridad.citas.RegistroEventos.Evento;
import pe.edu.solidaridad.citas.RegistroEventos.Tipo;

@Service
class ProcesosRegistro {
    private static final String MODELO = "registroPacientes";

    record Seguimiento(String instanciaId, String codigoFicha, String tareaActual,
                       String resultado, List<EtapaProceso> etapas) {}

    private final RegistroEventos eventos;
    private final ProcessEngine motor;
    private final Clock reloj;

    ProcesosRegistro(RegistroEventos eventos, ProcessEngine motor, Clock reloj) {
        this.eventos = eventos;
        this.motor = motor;
        this.reloj = reloj;
    }

    @Transactional
    public boolean aplicarSiguiente() {
        var pendiente = eventos.siguiente();
        if (pendiente.isEmpty()) return false;
        Evento evento = pendiente.get();
        String ficha = codigo(evento.pacienteId());
        if (evento.tipo() == Tipo.REGISTRADO) {
            var instancia = motor.getRuntimeService().startProcessInstanceByKey(MODELO, ficha);
            var tarea = motor.getTaskService().createTaskQuery().processInstanceId(instancia.getId())
                    .taskDefinitionKey("registro").singleResult();
            motor.getTaskService().complete(tarea.getId(), Map.of("requiereCorreo", evento.requiereCorreo(), "pacienteId", evento.pacienteId()));
        } else {
            var instancia = motor.getRuntimeService().createProcessInstanceQuery().processInstanceBusinessKey(ficha)
                    .processDefinitionKey(MODELO).singleResult();
            var espera = instancia == null ? null : motor.getRuntimeService().createExecutionQuery()
                    .processInstanceId(instancia.getId()).activityId("confirmacion").singleResult();
            if (espera == null) throw new IllegalStateException("El proceso " + ficha + " no está esperando confirmación.");
            motor.getRuntimeService().trigger(espera.getId());
        }
        eventos.confirmar(evento.id());
        return true;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Seguimiento consultar(long pacienteId) {
        String ficha = codigo(pacienteId);
        var instancia = motor.getHistoryService().createHistoricProcessInstanceQuery()
                .processDefinitionKey(MODELO).processInstanceBusinessKey(ficha).singleResult();
        if (instancia == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Esta ficha todavía no tiene un proceso disponible.");
        }
        List<Evento> aplicados = eventos.aplicados(pacienteId);
        Evento alta = aplicados.getFirst();
        Evento ultimo = aplicados.getLast();
        String resultado = instancia.getEndTime() == null ? null : switch (ultimo.tipo()) {
            case REGISTRADO -> "SIN_CORREO_DE_PRUEBA";
            case PUBLICADO -> "CONFIRMACION_PUBLICADA";
            case RETIRADO -> "CONFIRMACION_RETIRADA";
        };
        OffsetDateTime ahora = OffsetDateTime.now(reloj);
        OffsetDateTime inicioCorreo = alta.requiereCorreo() ? alta.ocurridaEn() : null;
        OffsetDateTime finCorreo = ultimo.tipo() == Tipo.REGISTRADO ? null : ultimo.ocurridaEn();
        return new Seguimiento(instancia.getId(), ficha, resultado == null ? "confirmacion" : null, resultado, List.of(
                EtapaProceso.medir("registro", alta.registroIniciadoEn(), alta.ocurridaEn(), ahora),
                EtapaProceso.medir("confirmacion", inicioCorreo, finCorreo, ahora)
        ));
    }

    private static String codigo(long id) {
        return "PAC-" + id;
    }
}
