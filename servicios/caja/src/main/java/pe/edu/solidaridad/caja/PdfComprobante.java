package pe.edu.solidaridad.caja;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class PdfComprobante {

    private static final Charset WIN_ANSI = Charset.forName("windows-1252");
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private PdfComprobante() {}

    static byte[] generar(Comprobante pago) {
        String tipo = pago.tipo() == Comprobante.Tipo.BOLETA ? "Boleta" : "Factura";
        List<String> lineas = new ArrayList<>(List.of(
                "Policlínico Solidaridad",
                tipo + " de demostración " + pago.getCodigo(),
                "Estado: " + pago.getEstado(),
                "Importe: S/ " + pago.importe().toPlainString(),
                "Paciente: " + pago.paciente(),
                "DNI: " + pago.dni(),
                "CITA-" + pago.citaId() + " · " + pago.especialidad(),
                "Turno: " + FECHA.format(pago.inicioCita()),
                "Método: " + pago.metodo().name(),
                "Registro: " + FECHA.format(pago.registradoEn().atZoneSameInstant(LIMA)) + " · " + pago.usuario(),
                "Documento de prueba sin validez tributaria."
        ));
        if (pago.anuladoEn() != null) {
            lineas.add("Anulación: " + FECHA.format(pago.anuladoEn().atZoneSameInstant(LIMA)) + " · " + pago.anuladoPor());
            lineas.add("Motivo: " + pago.motivoAnulacion());
        }

        var contenido = new StringBuilder("BT\n/Texto 12 Tf\n20 TL\n50 780 Td\n");
        for (String linea : lineas) {
            // Mantén cada línea dentro del área imprimible, incluso si el motivo contiene una palabra larga.
            String texto = linea.replaceAll("\\p{Cntrl}", " ");
            for (int inicio = 0; inicio < texto.length(); inicio += 64) {
                String fragmento = texto.substring(inicio, Math.min(inicio + 64, texto.length()));
                contenido.append('(').append(escapar(fragmento)).append(") Tj\nT*\n");
            }
        }
        contenido.append("ET\n");

        return documento(List.of(
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                        + "/Resources << /Font << /Texto 4 0 R >> >> /Contents 5 0 R >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>",
                "<< /Length " + contenido.toString().getBytes(WIN_ANSI).length + " >>\nstream\n"
                        + contenido + "endstream"
        ));
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static byte[] documento(List<String> objetos) {
        var salida = new ByteArrayOutputStream();
        salida.writeBytes("%PDF-1.4\n%âãÏÓ\n".getBytes(WIN_ANSI));
        var referencias = new StringBuilder("xref\n0 ").append(objetos.size() + 1).append("\n0000000000 65535 f \n");
        for (int i = 0; i < objetos.size(); i++) {
            referencias.append(String.format(Locale.ROOT, "%010d 00000 n \n", salida.size()));
            salida.writeBytes(((i + 1) + " 0 obj\n" + objetos.get(i) + "\nendobj\n").getBytes(WIN_ANSI));
        }
        int inicio = salida.size();
        salida.writeBytes((referencias + "trailer\n<< /Size " + (objetos.size() + 1)
                + " /Root 1 0 R >>\nstartxref\n" + inicio + "\n%%EOF\n").getBytes(WIN_ANSI));
        return salida.toByteArray();
    }
}
