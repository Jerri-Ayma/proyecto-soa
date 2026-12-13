package pe.edu.solidaridad.caja;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class CajaService {

    record VistaCita(CitaCaja cita, Comprobante comprobante) {
    }

    private final CajaRepository caja;

    CajaService(CajaRepository caja) {
        this.caja = caja;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public VistaCita consultar(long citaId) {
        return new VistaCita(cita(citaId), caja.porCita(citaId).orElse(null));
    }

    Comprobante comprobante(long id) {
        return caja.comprobante(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comprobante no encontrado."));
    }

    List<Comprobante> recientes() {
        return caja.recientes();
    }

    @Transactional
    public Comprobante cobrar(long citaId, NuevoPago pago, String usuario) {
        if (!caja.bloquearCita(citaId)) throw citaNoEncontrada();
        CitaCaja cita = cita(citaId);
        if (cita.compensacionPendiente()) {
            throw conflicto("La anulación todavía se está procesando. Actualiza la cita antes de volver a cobrar.");
        }
        if (caja.porCita(citaId).isPresent()) throw yaPagada();
        if (!"PROGRAMADA".equals(cita.estado()) && !"ATENDIDA".equals(cita.estado())) {
            throw conflicto("Solo se pueden cobrar citas programadas o atendidas.");
        }
        if (cita.tarifa() == null) throw conflicto("La especialidad no tiene una tarifa configurada.");
        if (pago.especialidadId() != cita.especialidadId() || !cita.inicio().equals(pago.inicioCita())
                || cita.tarifa().compareTo(pago.importeEsperado()) != 0) {
            throw conflicto("La cita o la tarifa cambió. Vuelve a consultar la cita antes de cobrar.");
        }
        return caja.guardar(cita, pago, usuario).orElseThrow(CajaService::yaPagada);
    }

    @Transactional
    public Comprobante anular(long id, String motivo, String usuario) {
        long citaId = comprobante(id).citaId();
        if (!caja.bloquearCita(citaId)) throw citaNoEncontrada();
        if (!"PROGRAMADA".equals(cita(citaId).estado())) {
            throw conflicto("Solo se pueden anular comprobantes de citas programadas.");
        }
        return caja.anular(id, motivo.strip(), usuario)
                .orElseThrow(() -> conflicto("Este comprobante ya está anulado."));
    }

    private CitaCaja cita(long id) {
        return caja.cita(id).orElseThrow(CajaService::citaNoEncontrada);
    }

    private static ResponseStatusException citaNoEncontrada() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada.");
    }

    private static ResponseStatusException yaPagada() {
        return conflicto("Esta cita ya tiene un pago registrado.");
    }

    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }
}
