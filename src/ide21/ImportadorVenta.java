package ide21;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ImportadorVenta {
    // Formato escrito por MODEL.Reservas.toString(). Los campos originales carecen de escape.
    private static final Pattern REGISTRO = Pattern.compile(
            "Reserva\\{nombre='(.*?)', codigo='(.*?)', cancha='(.*?)', turno='(.*?)', fecha='(.*?)'\\}");
    private static final Pattern SEPARADOR = Pattern.compile("', (?:codigo|cancha|turno|fecha)='");

    private ImportadorVenta() {
    }

    static List<Reserva> leer(Path origen) throws IOException {
        try (BufferedReader lector = Files.newBufferedReader(origen, StandardCharsets.UTF_8)) {
            List<Reserva> reservas = new ArrayList<>();
            String linea;
            int numero = 0;
            while ((linea = lector.readLine()) != null) {
                numero++;
                if (SEPARADOR.matcher(linea).results().count() != 4) {
                    throw new IOException("Registro ambiguo o inválido en el archivo original, línea " + numero + ".");
                }
                Matcher campos = REGISTRO.matcher(linea);
                if (!campos.matches()) {
                    throw new IOException("Registro inválido en el archivo original, línea " + numero + ".");
                }
                try {
                    reservas.add(new Reserva(UUID.randomUUID(), campos.group(1), campos.group(2),
                            campos.group(3), Reserva.Turno.leer(campos.group(4)), Reserva.leerFecha(campos.group(5))));
                } catch (IllegalArgumentException error) {
                    throw new IOException("Registro inválido en el archivo original, línea " + numero
                            + ". " + error.getMessage(), error);
                }
            }
            return reservas;
        }
    }
}
