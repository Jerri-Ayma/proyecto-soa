package pe.edu.solidaridad.clinica;

import java.time.OffsetDateTime;
import java.util.List;

record BusquedaConsultas(int pagina, boolean haySiguiente, List<Resultado> resultados) {
    record Resultado(long consultaId, long pacienteId, long citaId, String dni,
            String nombres, String apellidos, OffsetDateTime registradaEn) {
    }
}
