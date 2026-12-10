package pe.edu.solidaridad.autenticacion;

public record Usuario(long id, String usuario, Rol rol, boolean activo) {
}
