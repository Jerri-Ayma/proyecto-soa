package pe.edu.solidaridad.farmacia;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/farmacia")
class FarmaciaController {

    record NuevoProducto(@NotBlank @Size(max = 160) String nombre,
                         @NotNull @PositiveOrZero @Max(1000000) Integer stockInicial) {
    }

    record Entrada(@Positive @Max(1000000) int cantidad) {
    }

    record NuevaEntrega(@NotNull @Size(min = 1, max = 20) List<@NotNull @Valid CantidadEntrega> medicamentos) {
    }

    private final FarmaciaService farmacia;

    FarmaciaController(FarmaciaService farmacia) {
        this.farmacia = farmacia;
    }

    @GetMapping("/inventario")
    List<Producto> productos() {
        return farmacia.productos();
    }

    @PostMapping("/inventario")
    ResponseEntity<Producto> crearProducto(@RequestBody @Valid NuevoProducto producto, @AuthenticationPrincipal Jwt jwt) {
        var creado = farmacia.crearProducto(producto.nombre(), producto.stockInicial(), jwt.getSubject());
        return ResponseEntity.status(201).body(creado);
    }

    @PostMapping("/inventario/{id}/entradas")
    Producto ingresar(@PathVariable("id") @Positive long id, @RequestBody @Valid Entrada entrada,
            @AuthenticationPrincipal Jwt jwt) {
        return farmacia.ingresar(id, entrada.cantidad(), jwt.getSubject());
    }

    @GetMapping("/recetas/{id}")
    ResponseEntity<RecetaFarmacia> receta(@PathVariable("id") @Positive long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(farmacia.receta(id));
    }

    @GetMapping("/dispensaciones")
    ResponseEntity<List<RecetaFarmacia.Entrega>> entregas() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(farmacia.ultimasEntregas());
    }

    @PostMapping("/recetas/{id}/dispensacion")
    ResponseEntity<RecetaFarmacia.Entrega> dispensar(@PathVariable("id") @Positive long id, @RequestBody @Valid NuevaEntrega datos,
            @AuthenticationPrincipal Jwt jwt) {
        var entrega = farmacia.dispensar(id, jwt.getSubject(), datos.medicamentos());
        return ResponseEntity.created(URI.create("/api/v1/farmacia/recetas/" + id))
                .cacheControl(CacheControl.noStore()).body(entrega);
    }
}
