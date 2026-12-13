package pe.edu.solidaridad.caja;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/caja")
class CajaController {

    private final CajaService caja;

    CajaController(CajaService caja) {
        this.caja = caja;
    }

    @GetMapping("/citas/{id}")
    ResponseEntity<CajaService.VistaCita> cita(@PathVariable("id") @Positive long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(caja.consultar(id));
    }

    @PostMapping("/citas/{id}/pagos")
    ResponseEntity<Comprobante> cobrar(@PathVariable("id") @Positive long id, @RequestBody @Valid NuevoPago datos,
            @AuthenticationPrincipal Jwt jwt) {
        var pago = caja.cobrar(id, datos, jwt.getSubject());
        return ResponseEntity.created(URI.create("/api/v1/caja/comprobantes/" + pago.id()))
                .cacheControl(CacheControl.noStore()).body(pago);
    }

    @GetMapping("/comprobantes/{id}")
    ResponseEntity<Comprobante> comprobante(@PathVariable("id") @Positive long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(caja.comprobante(id));
    }

    @GetMapping(value = "/comprobantes/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    ResponseEntity<byte[]> pdf(@PathVariable("id") @Positive long id) {
        var pago = caja.comprobante(id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(pago.getCodigo() + ".pdf").build().toString())
                .body(PdfComprobante.generar(pago));
    }

    @GetMapping("/comprobantes")
    ResponseEntity<List<Comprobante>> recientes() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(caja.recientes());
    }

    @PatchMapping("/comprobantes/{id}/anulacion")
    ResponseEntity<Comprobante> anular(@PathVariable("id") @Positive long id,
            @RequestBody @Valid NuevaAnulacion datos, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(caja.anular(id, datos.motivo(), jwt.getSubject()));
    }
}
