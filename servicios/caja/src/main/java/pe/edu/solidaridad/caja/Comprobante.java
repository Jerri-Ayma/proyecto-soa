package pe.edu.solidaridad.caja;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

public record Comprobante(long id, long citaId, String paciente, String dni, String especialidad, LocalDateTime inicioCita,
                          BigDecimal importe, Metodo metodo, Tipo tipo, String usuario, OffsetDateTime registradoEn,
                          OffsetDateTime anuladoEn, String anuladoPor, String motivoAnulacion, boolean anulable) {

    public enum Metodo { EFECTIVO, TARJETA, TRANSFERENCIA }

    public enum Tipo { BOLETA, FACTURA }

    public String getCodigo() {
        return (tipo == Tipo.BOLETA ? "BOL-" : "FAC-") + id;
    }

    public String getMoneda() {
        return "PEN";
    }

    public String getEstado() {
        return anuladoEn == null ? "VIGENTE" : "ANULADO";
    }
}
