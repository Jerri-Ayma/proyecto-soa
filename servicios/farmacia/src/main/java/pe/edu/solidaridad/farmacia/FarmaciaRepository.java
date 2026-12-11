package pe.edu.solidaridad.farmacia;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class FarmaciaRepository {

    private record Fila(String paciente, String dni, String medico, OffsetDateTime emitidaEn,
                        RecetaFarmacia.Medicamento medicamento, RecetaFarmacia.Entrega entrega) {
    }

    private static final RowMapper<RecetaFarmacia.Entrega> ENTREGA = (rs, fila) -> new RecetaFarmacia.Entrega(
            rs.getLong("id"), rs.getLong("receta_id"), rs.getString("usuario"),
            rs.getObject("entregada_en", OffsetDateTime.class));

    private final JdbcClient jdbc;

    FarmaciaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Producto> productos() {
        return jdbc.sql("SELECT id, nombre, stock FROM farmacia.productos ORDER BY nombre_clave")
                .query(Producto.class).list();
    }

    Optional<Producto> crearProducto(String nombre, int stock) {
        return jdbc.sql("""
                INSERT INTO farmacia.productos (nombre, stock) VALUES (:nombre, :stock)
                ON CONFLICT (nombre_clave) DO NOTHING
                RETURNING id, nombre, stock
                """).param("nombre", nombre).param("stock", stock).query(Producto.class).optional();
    }

    boolean existeProducto(long id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM farmacia.productos WHERE id = :id)")
                .param("id", id).query(Boolean.class).single();
    }

    Optional<Producto> ingresar(long id, int cantidad) {
        return jdbc.sql("""
                UPDATE farmacia.productos SET stock = stock + :cantidad
                WHERE id = :id AND stock + :cantidad <= 1000000
                RETURNING id, nombre, stock
                """).param("id", id).param("cantidad", cantidad).query(Producto.class).optional();
    }

    void registrarEntrada(long productoId, int cantidad, String usuario) {
        jdbc.sql("""
                INSERT INTO farmacia.entradas (producto_id, cantidad, usuario) VALUES (:id, :cantidad, :usuario)
                """).param("id", productoId).param("cantidad", cantidad).param("usuario", usuario).update();
    }

    Optional<RecetaFarmacia> buscarReceta(long id) {
        List<Fila> filas = jdbc.sql("""
                SELECT v.paciente, v.dni, v.medico, v.emitida_en, v.posicion, v.nombre, v.dosis, v.frecuencia,
                       v.duracion, p.id AS producto_id, p.stock, d.id, d.receta_id, d.usuario, d.entregada_en,
                       dm.cantidad AS entregadas
                FROM clinica.recetas_para_farmacia v
                LEFT JOIN farmacia.productos p ON p.nombre_clave = farmacia.clave_medicamento(v.nombre)
                LEFT JOIN farmacia.dispensaciones d ON d.receta_id = v.receta_id
                LEFT JOIN farmacia.dispensacion_medicamentos dm
                    ON dm.dispensacion_id = d.id AND dm.posicion = v.posicion
                WHERE v.receta_id = :id ORDER BY v.posicion
                """).param("id", id).query((rs, fila) -> new Fila(
                rs.getString("paciente"), rs.getString("dni"), rs.getString("medico"),
                rs.getObject("emitida_en", OffsetDateTime.class),
                new RecetaFarmacia.Medicamento(rs.getInt("posicion"), rs.getString("nombre"),
                        rs.getString("dosis"), rs.getString("frecuencia"), rs.getString("duracion"),
                        rs.getObject("producto_id", Long.class), rs.getObject("stock", Integer.class),
                        rs.getObject("entregadas", Integer.class)),
                rs.getObject("id", Long.class) == null ? null : ENTREGA.mapRow(rs, fila))).list();
        return filas.stream().findFirst().map(fila -> new RecetaFarmacia(id, fila.paciente(), fila.dni(), fila.medico(),
                fila.emitidaEn(), filas.stream().map(Fila::medicamento).toList(), fila.entrega()));
    }

    List<RecetaFarmacia.Entrega> ultimasEntregas() {
        return jdbc.sql("""
                SELECT id, receta_id, usuario, entregada_en FROM farmacia.dispensaciones ORDER BY id DESC LIMIT 50
                """).query(ENTREGA).list();
    }

    Optional<RecetaFarmacia.Entrega> crearEntrega(long recetaId, String usuario) {
        return jdbc.sql("""
                INSERT INTO farmacia.dispensaciones (receta_id, usuario) VALUES (:id, :usuario)
                ON CONFLICT (receta_id) DO NOTHING
                RETURNING id, receta_id, usuario, entregada_en
                """).param("id", recetaId).param("usuario", usuario).query(ENTREGA).optional();
    }

    boolean descontar(long productoId, int cantidad) {
        return jdbc.sql("""
                UPDATE farmacia.productos SET stock = stock - :cantidad WHERE id = :id AND stock >= :cantidad
                """).param("id", productoId).param("cantidad", cantidad).update() == 1;
    }

    void registrarMedicamento(long entregaId, int posicion, long productoId, int cantidad) {
        jdbc.sql("""
                INSERT INTO farmacia.dispensacion_medicamentos (dispensacion_id, posicion, producto_id, cantidad)
                VALUES (:entregaId, :posicion, :productoId, :cantidad)
                """).param("entregaId", entregaId).param("posicion", posicion)
                .param("productoId", productoId).param("cantidad", cantidad).update();
    }
}
