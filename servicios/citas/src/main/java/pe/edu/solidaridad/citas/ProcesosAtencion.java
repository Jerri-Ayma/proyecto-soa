package pe.edu.solidaridad.citas;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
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

    record Etapa(String clave, OffsetDateTime iniciadaEn, OffsetDateTime finalizadaEn, Long duracionMs) {}
    record Seguimiento(String instanciaId, String codigoReserva, String tareaActual,
                       String resultado, List<Etapa> etapas) {}

    private final FlujoEventos eventos;
    private final ProcessEngine motor;
    private final Clock reloj;

    ProcesosAtencion(FlujoEventos eventos, ProcessEngine motor, Clock reloj) {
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
            case ATENDIDA -> "medico";
            case NO_ASISTIO -> tarea != null && "medico".equals(tarea.getTaskDefinitionKey()) ? "medico" : "caja";
        };
        if (tarea == null || !esperada.equals(tarea.getTaskDefinitionKey())) {
            throw new IllegalStateException("El motor no tiene la tarea " + esperada + " para " + codigo);
        }
        motor.getTaskService().complete(tarea.getId(), Map.of("pagoConfirmado", evento.tipo() == Tipo.PAGADA));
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
        OffsetDateTime pago = aplicados.stream().filter(e -> e.tipo() == Tipo.PAGADA)
                .map(Evento::ocurridaEn).findFirst().orElse(null);
        Evento ultimo = aplicados.getLast();
        OffsetDateTime cierre = instancia.getEndTime() == null ? null : ultimo.ocurridaEn();
        Task tarea = tareaActiva(codigo);
        OffsetDateTime ahora = OffsetDateTime.now(reloj);
        return new Seguimiento(instancia.getId(), codigo, tarea == null ? null : tarea.getTaskDefinitionKey(),
                cierre == null ? null : ultimo.tipo().name(), List.of(
                    etapa("recepcion", reserva.recepcionIniciadaEn(), reserva.ocurridaEn(), ahora),
                    etapa("caja", reserva.ocurridaEn(), pago == null ? cierre : pago, ahora),
                    etapa("medico", pago, pago == null ? null : cierre, ahora)
                ));
    }

    private Task tareaActiva(String codigo) {
        return motor.getTaskService().createTaskQuery().processInstanceBusinessKey(codigo).singleResult();
    }

    private static Etapa etapa(String clave, OffsetDateTime inicio, OffsetDateTime fin, OffsetDateTime ahora) {
        Long duracion = inicio == null ? null
                : Math.max(0, Duration.between(inicio, fin == null ? ahora : fin).toMillis());
        return new Etapa(clave, inicio, fin, duracion);
    }

    private static String codigoReserva(long id) {
        return "CITA-" + id;
    }
}
