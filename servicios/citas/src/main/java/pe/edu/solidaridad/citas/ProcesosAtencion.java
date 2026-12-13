package pe.edu.solidaridad.citas;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import org.flowable.engine.ProcessEngine;
import org.flowable.task.api.Task;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.solidaridad.citas.FlujoEventos.Evento;
import pe.edu.solidaridad.citas.FlujoEventos.Tipo;

@Service
class ProcesosAtencion {
    private static final String PROCESO = "atencionMedica";

    record Seguimiento(String instanciaId, String codigoReserva, String tareaActual,
                       String resultado, List<EtapaProceso> etapas) {}

    private final FlujoEventos eventos;
    private final ProcessEngine motor;
    private final Clock reloj;
    private final CompensarPago compensacion;

    ProcesosAtencion(FlujoEventos eventos, ProcessEngine motor, Clock reloj, CompensarPago compensacion) {
        this.compensacion = compensacion;
        this.eventos = eventos;
        this.motor = motor;
        this.reloj = reloj;
    }

    @Transactional
    public boolean aplicarSiguiente() {
        var pendiente = eventos.siguiente();
        if (pendiente.isEmpty()) return false;
        Evento evento = pendiente.get();
        String codigo = codigoReserva(evento.citaId());
        if (evento.tipo() == Tipo.RESERVADA) {
            motor.getRuntimeService().startProcessInstanceByKey(PROCESO, codigo);
        }
        Task tarea = tareaActiva(codigo);
        String esperada = switch (evento.tipo()) {
            case RESERVADA -> "recepcion";
            case PAGADA, CANCELADA -> "caja";
            case ATENDIDA, PAGO_ANULADO -> "medico";
            case NO_ASISTIO -> tarea != null && "medico".equals(tarea.getTaskDefinitionKey()) ? "medico" : "caja";
        };
        if (tarea == null || !esperada.equals(tarea.getTaskDefinitionKey())) {
            throw new IllegalStateException("El motor no tiene la tarea " + esperada + " para " + codigo);
        }
        completar(tarea, evento);
        eventos.confirmar(evento.id());
        return true;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Seguimiento consultar(long citaId) {
        String codigo = codigoReserva(citaId);
        var instancia = motor.getHistoryService().createHistoricProcessInstanceQuery()
                .processDefinitionKey(PROCESO).processInstanceBusinessKey(codigo).singleResult();
        if (instancia == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Esta cita todavía no tiene un proceso disponible.");
        }
        List<Evento> aplicados = eventos.aplicados(citaId);
        Evento reserva = aplicados.getFirst();
        OffsetDateTime pago = aplicados.reversed().stream()
                .filter(e -> e.tipo() == Tipo.PAGADA || e.tipo() == Tipo.PAGO_ANULADO)
                .findFirst().filter(e -> e.tipo() == Tipo.PAGADA).map(Evento::ocurridaEn).orElse(null);
        OffsetDateTime inicioCaja = aplicados.reversed().stream().filter(e -> e.tipo() == Tipo.PAGO_ANULADO)
                .map(Evento::ocurridaEn).findFirst().orElse(reserva.ocurridaEn());
        Evento ultimo = aplicados.getLast();
        OffsetDateTime cierre = instancia.getEndTime() == null ? null : ultimo.ocurridaEn();
        Task tarea = tareaActiva(codigo);
        OffsetDateTime ahora = OffsetDateTime.now(reloj);
        return new Seguimiento(instancia.getId(), codigo, tarea == null ? null : tarea.getTaskDefinitionKey(),
                cierre == null ? null : ultimo.tipo().name(), List.of(
                    EtapaProceso.medir("recepcion", reserva.recepcionIniciadaEn(), reserva.ocurridaEn(), ahora),
                    EtapaProceso.medir("caja", inicioCaja, pago == null ? cierre : pago, ahora),
                    EtapaProceso.medir("medico", pago, pago == null ? null : cierre, ahora)
                ));
    }

    private Task tareaActiva(String codigo) {
        return motor.getTaskService().createTaskQuery().processInstanceBusinessKey(codigo).singleResult();
    }

    private void completar(Task tarea, Evento evento) {
        boolean anulado = evento.tipo() == Tipo.PAGO_ANULADO;
        var variables = new HashMap<String, Object>();
        variables.put("pagoConfirmado", evento.tipo() == Tipo.PAGADA);
        variables.put("pagoAnulado", anulado);
        if (anulado) {
            var modelo = motor.getRepositoryService().getBpmnModel(tarea.getProcessDefinitionId());
            if (modelo.getFlowElement("compensarAnulacion") == null) {
                compensacion.aplicar(evento);
                if (modelo.getFlowElement("decisionMedica") == null) {
                    motor.getRuntimeService().createChangeActivityStateBuilder()
                            .processInstanceId(tarea.getProcessInstanceId())
                            .moveExecutionToActivityId(tarea.getExecutionId(), "caja").changeState();
                    return;
                }
            } else {
                variables.put("eventoAnulacion", evento.id());
            }
        }
        motor.getTaskService().complete(tarea.getId(), variables);
    }

    private static String codigoReserva(long id) {
        return "CITA-" + id;
    }
}
