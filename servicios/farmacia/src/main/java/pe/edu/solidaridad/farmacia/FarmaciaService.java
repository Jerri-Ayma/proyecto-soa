package pe.edu.solidaridad.farmacia;

import java.util.HashMap;
import java.util.List;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class FarmaciaService {

    private final FarmaciaRepository farmacia;

    FarmaciaService(FarmaciaRepository farmacia) {
        this.farmacia = farmacia;
    }

    List<Producto> productos() {
        return farmacia.productos();
    }

    List<RecetaFarmacia.Entrega> ultimasEntregas() {
        return farmacia.ultimasEntregas();
    }

    RecetaFarmacia receta(long id) {
        return farmacia.buscarReceta(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Receta no encontrada."));
    }

    @Transactional
    public Producto crearProducto(String nombre, int stock, String usuario) {
        var producto = farmacia.crearProducto(nombre.strip(), stock)
                .orElseThrow(() -> conflicto("Ya existe un medicamento con ese nombre."));
        if (stock > 0) farmacia.registrarEntrada(producto.id(), stock, usuario);
        return producto;
    }

    @Transactional
    public Producto ingresar(long id, int cantidad, String usuario) {
        var producto = farmacia.ingresar(id, cantidad).orElseThrow(() -> {
            if (!farmacia.existeProducto(id)) {
                return new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicamento no encontrado.");
            }
            return conflicto("La entrada supera el límite de existencias.");
        });
        farmacia.registrarEntrada(id, cantidad, usuario);
        return producto;
    }

    @Transactional
    public RecetaFarmacia.Entrega dispensar(long recetaId, String usuario, List<CantidadEntrega> solicitud) {
        RecetaFarmacia receta = receta(recetaId);
        if (receta.entrega() != null) throw conflicto("La receta ya fue dispensada.");

        var cantidades = new HashMap<Integer, Integer>();
        for (CantidadEntrega linea : solicitud) {
            if (cantidades.putIfAbsent(linea.posicion(), linea.cantidad()) != null) throw cantidadesInvalidas();
        }
        if (cantidades.size() != receta.medicamentos().size()) throw cantidadesInvalidas();

        // El orden por producto evita tomar las mismas filas en orden inverso desde dos pedidos.
        var totales = new TreeMap<Long, Integer>();
        var nombres = new HashMap<Long, String>();
        for (var item : receta.medicamentos()) {
            Integer cantidad = cantidades.get(item.posicion());
            if (cantidad == null) throw cantidadesInvalidas();
            if (item.productoId() == null) throw conflicto("Falta registrar en inventario: " + item.nombre() + ".");
            totales.merge(item.productoId(), cantidad, Integer::sum);
            nombres.put(item.productoId(), item.nombre());
        }

        var entrega = farmacia.crearEntrega(recetaId, usuario)
                .orElseThrow(() -> conflicto("La receta ya fue dispensada."));
        totales.forEach((id, cantidad) -> {
            if (!farmacia.descontar(id, cantidad)) throw conflicto("Stock insuficiente para " + nombres.get(id) + ".");
        });
        receta.medicamentos().forEach(item -> farmacia.registrarMedicamento(
                entrega.id(), item.posicion(), item.productoId(), cantidades.get(item.posicion())));
        return entrega;
    }

    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }

    private static ResponseStatusException cantidadesInvalidas() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica una cantidad para cada renglón de la receta.");
    }
}
