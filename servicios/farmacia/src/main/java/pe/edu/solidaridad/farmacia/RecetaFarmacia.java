package pe.edu.solidaridad.farmacia;

import java.time.OffsetDateTime;
import java.util.List;

public record RecetaFarmacia(long id, String paciente, String dni, String medico, OffsetDateTime emitidaEn,
        List<Medicamento> medicamentos, Entrega entrega) {

    public record Medicamento(int posicion, String nombre, String dosis, String frecuencia, String duracion,
            Long productoId, Integer stock, Integer entregadas) {
    }

    public record Entrega(long id, long recetaId, String usuario, OffsetDateTime entregadaEn) {
    }
}
