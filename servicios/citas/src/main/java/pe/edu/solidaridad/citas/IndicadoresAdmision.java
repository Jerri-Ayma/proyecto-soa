package pe.edu.solidaridad.citas;

record IndicadoresAdmision(Medicion registro, Medicion agendamiento) {
    record Medicion(long muestras, Long promedioMs) {}
}
