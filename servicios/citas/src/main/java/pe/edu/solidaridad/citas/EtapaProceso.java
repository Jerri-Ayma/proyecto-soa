package pe.edu.solidaridad.citas;

import java.time.Duration;
import java.time.OffsetDateTime;

record EtapaProceso(String clave, OffsetDateTime iniciadaEn, OffsetDateTime finalizadaEn, Long duracionMs) {
    static EtapaProceso medir(String clave, OffsetDateTime inicio, OffsetDateTime fin, OffsetDateTime ahora) {
        Long duracion = inicio == null ? null
                : Math.max(0, Duration.between(inicio, fin == null ? ahora : fin).toMillis());
        return new EtapaProceso(clave, inicio, fin, duracion);
    }
}
