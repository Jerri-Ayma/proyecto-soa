package pe.edu.solidaridad.gateway;

enum ServicioGateway {
    GATEWAY("Gateway", null),
    AUTENTICACION("Autenticación", "/api/v1/usuarios"),
    PACIENTES("Pacientes", "/api/v1/pacientes/buscar?dni=00000000"),
    CITAS("Citas", "/api/v1/especialidades"),
    CLINICA("Clínica", "/api/v1/historias/paciente/1"),
    FARMACIA("Farmacia", "/api/v1/farmacia/dispensaciones"),
    CAJA("Caja", "/api/v1/caja/comprobantes"),
    NOTIFICACIONES("Notificaciones", "/api/v1/notificaciones/correos");

    final String nombre;
    final String rutaPrueba;

    ServicioGateway(String nombre, String rutaPrueba) {
        this.nombre = nombre;
        this.rutaPrueba = rutaPrueba;
    }

    static ServicioGateway paraRuta(String ruta) {
        String[] segmentos = ruta.split("/", 5);
        if (segmentos.length < 4) return GATEWAY;
        return switch (segmentos[3]) {
            case "auth", "usuarios" -> AUTENTICACION;
            case "pacientes" -> PACIENTES;
            case "citas", "especialidades", "reportes", "procesos", "encuestas" -> CITAS;
            case "historias", "laboratorio" -> CLINICA;
            case "farmacia" -> FARMACIA;
            case "caja" -> CAJA;
            case "notificaciones" -> NOTIFICACIONES;
            default -> GATEWAY;
        };
    }
}
