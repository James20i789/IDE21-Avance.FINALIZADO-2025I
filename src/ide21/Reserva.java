package ide21;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

record Reserva(UUID id, String nombre, String codigo, String cancha, Turno turno, LocalDate fecha) {
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter
            .ofPattern("dd/MM/uuuu", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    private static final Pattern ESPACIOS = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);

    Reserva {
        Objects.requireNonNull(id);
        nombre = texto(nombre, "El nombre");
        codigo = texto(codigo, "El código");
        cancha = texto(cancha, "La cancha");
        Objects.requireNonNull(turno);
        if (fecha.getYear() < 1 || fecha.getYear() > 9999) {
            throw new IllegalArgumentException("La fecha debe tener un año entre 0001 y 9999.");
        }
    }

    static LocalDate leerFecha(String valor) {
        try {
            return LocalDate.parse(valor.strip(), FORMATO_FECHA);
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Ingresa una fecha válida con el formato dd/MM/aaaa.");
        }
    }

    String fechaVisible() {
        return FORMATO_FECHA.format(fecha);
    }

    Horario horario() {
        String normalizada = Normalizer.normalize(cancha.toLowerCase(Locale.ROOT), Normalizer.Form.NFC);
        String claveCancha = ESPACIOS.matcher(normalizada).replaceAll(" ").strip();
        return new Horario(claveCancha, turno, fecha);
    }

    private static String texto(String valor, String campo) {
        if (valor.codePoints().allMatch(caracter -> Character.isWhitespace(caracter) || Character.isSpaceChar(caracter))
                || valor.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(campo + " requiere texto sin caracteres de control.");
        }
        return valor.strip();
    }

    record Horario(String cancha, Turno turno, LocalDate fecha) {
    }

    enum Turno {
        MANANA("Mañana"),
        NOCHE("Noche");

        final String etiqueta;

        Turno(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        static Turno leer(String valor) {
            return switch (Normalizer.normalize(valor.strip(), Normalizer.Form.NFC).toLowerCase(Locale.ROOT)) {
                case "mañana", "manana" -> MANANA;
                case "noche" -> NOCHE;
                default -> throw new IllegalArgumentException("El turno debe ser Mañana o Noche.");
            };
        }
    }
}
