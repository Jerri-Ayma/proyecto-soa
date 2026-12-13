package pe.edu.solidaridad.citas;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import org.flowable.engine.ProcessEngine;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class ProcesosFacturacion {
    private static final String MODELO = "facturacionCitas";

    enum Tipo { EMITIDO, ANULADO, CERRADO }
    record Evento(long id, String codigo, Tipo tipo, OffsetDateTime ocurridaEn) {}
    record Seguimiento(String instanciaId, String codigoComprobante, String tareaActual,
                       String resultado, List<EtapaProceso> etapas) {}

    private final JdbcClient jdbc;
    private final ProcessEngine motor;
    private final Clock reloj;

    ProcesosFacturacion(JdbcClient jdbc, ProcessEngine motor, Clock reloj) {
        this.jdbc = jdbc;
        this.motor = motor;
        this.reloj = reloj;
    }

    @Transactional
    public boolean aplicarSiguiente() {
        var pendiente = jdbc.sql("""
                SELECT e.id, e.codigo, e.tipo, e.ocurrida_en FROM citas.facturacion_eventos e
                WHERE e.procesada_en IS NULL AND NOT EXISTS (
                    SELECT 1 FROM citas.facturacion_eventos anterior
                    WHERE anterior.comprobante_id = e.comprobante_id
                      AND anterior.id < e.id AND anterior.procesada_en IS NULL
                )
                ORDER BY e.id LIMIT 1 FOR UPDATE OF e SKIP LOCKED
                """).query(Evento.class).optional();
        if (pendiente.isEmpty()) return false;
        Evento evento = pendiente.get();
        var runtime = motor.getRuntimeService();
        if (evento.tipo() == Tipo.EMITIDO) {
            var instancia = runtime.startProcessInstanceByKey(MODELO, evento.codigo());
            var tarea = motor.getTaskService().createTaskQuery().processInstanceId(instancia.getId())
                    .taskDefinitionKey("emision").singleResult();
            motor.getTaskService().complete(tarea.getId());
        } else {
            var instancia = runtime.createProcessInstanceQuery().processDefinitionKey(MODELO)
                    .processInstanceBusinessKey(evento.codigo()).singleResult();
            var espera = instancia == null ? null : runtime.createExecutionQuery()
                    .processInstanceId(instancia.getId()).activityId("liquidacion").singleResult();
            if (espera == null) throw new IllegalStateException("El proceso de " + evento.codigo() + " no espera un cierre.");
            runtime.setVariable(instancia.getId(), "anulado", evento.tipo() == Tipo.ANULADO);
            runtime.trigger(espera.getId());
        }
        jdbc.sql("UPDATE citas.facturacion_eventos SET procesada_en = clock_timestamp() WHERE id = :id")
                .param("id", evento.id()).update();
        return true;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Seguimiento consultar(long id) {
        List<Evento> eventos = jdbc.sql("""
                SELECT id, codigo, tipo, ocurrida_en FROM citas.facturacion_eventos
                WHERE comprobante_id = :id AND procesada_en IS NOT NULL ORDER BY id
                """).param("id", id).query(Evento.class).list();
        if (eventos.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Este comprobante todavía no tiene un proceso disponible.");
        Evento emision = eventos.getFirst();
        Evento ultimo = eventos.getLast();
        var instancia = motor.getHistoryService().createHistoricProcessInstanceQuery()
                .processDefinitionKey(MODELO).processInstanceBusinessKey(emision.codigo()).singleResult();
        boolean cerrado = instancia.getEndTime() != null;
        String resultado = cerrado ? (ultimo.tipo() == Tipo.ANULADO ? "ANULADO" : "VIGENTE") : null;
        OffsetDateTime ahora = OffsetDateTime.now(reloj);
        return new Seguimiento(instancia.getId(), emision.codigo(), cerrado ? null : "liquidacion", resultado, List.of(
                EtapaProceso.medir("emision", null, emision.ocurridaEn(), ahora),
                EtapaProceso.medir("liquidacion", emision.ocurridaEn(), cerrado ? ultimo.ocurridaEn() : null, ahora)
        ));
    }
}
