package ide21;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class ReservasArchivo implements AutoCloseable {
    private static final String CABECERA = "IDE21\t1";
    private final Path archivo;
    private final FileChannel bloqueo;
    private List<Reserva> reservas;

    private ReservasArchivo(Path archivo, FileChannel bloqueo, List<Reserva> reservas) {
        this.archivo = archivo;
        this.bloqueo = bloqueo;
        this.reservas = reservas;
    }

    static ReservasArchivo abrir(Path directorio) throws IOException {
        Files.createDirectories(directorio);
        Path archivo = directorio.resolve("reservas.tsv");
        FileChannel bloqueo = FileChannel.open(directorio.resolve("reservas.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            try {
                if (bloqueo.tryLock() == null) {
                    throw new IOException("Ya hay otra sesión abierta en este directorio de datos.");
                }
            } catch (OverlappingFileLockException error) {
                throw new IOException("Ya hay otra sesión abierta en este directorio de datos.", error);
            }
            return new ReservasArchivo(archivo, bloqueo, cargar(archivo));
        } catch (IOException | RuntimeException error) {
            try {
                bloqueo.close();
            } catch (IOException cierre) {
                error.addSuppressed(cierre);
            }
            throw error;
        }
    }

    List<Reserva> listar() {
        return reservas;
    }

    void guardar(List<Reserva> cambios) throws IOException {
        List<Reserva> nuevasReservas = List.copyOf(cambios);
        validar(nuevasReservas);
        Path temporal = Files.createTempFile(archivo.getParent(), "reservas-", ".tmp");
        try {
            try (FileChannel canal = FileChannel.open(temporal, StandardOpenOption.WRITE);
                    BufferedWriter salida = new BufferedWriter(Channels.newWriter(canal, StandardCharsets.UTF_8))) {
                salida.write(CABECERA);
                salida.write('\n');
                for (Reserva reserva : nuevasReservas) {
                    salida.write(String.join("\t", reserva.id().toString(), reserva.nombre(), reserva.codigo(),
                            reserva.cancha(), reserva.turno().name(), reserva.fecha().toString()));
                    salida.write('\n');
                }
                salida.flush();
                canal.force(true);
            }
            Files.move(temporal, archivo, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            reservas = nuevasReservas;
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private static List<Reserva> cargar(Path archivo) throws IOException {
        BufferedReader lector;
        try {
            lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8);
        } catch (NoSuchFileException error) {
            return List.of();
        }
        try (lector) {
            if (!CABECERA.equals(lector.readLine())) {
                throw new IOException("Cabecera inválida en reservas.tsv.");
            }
            List<Reserva> cargadas = new ArrayList<>();
            String linea;
            int numero = 1;
            while ((linea = lector.readLine()) != null) {
                numero++;
                String[] datos = linea.split("\t", -1);
                if (datos.length != 6) {
                    throw new IOException("Registro inválido en reservas.tsv, línea " + numero + ".");
                }
                try {
                    cargadas.add(new Reserva(UUID.fromString(datos[0]), datos[1], datos[2], datos[3],
                            Reserva.Turno.valueOf(datos[4]), LocalDate.parse(datos[5])));
                } catch (IllegalArgumentException | DateTimeParseException error) {
                    throw new IOException("Registro inválido en reservas.tsv, línea " + numero + ".", error);
                }
            }
            try {
                validar(cargadas);
            } catch (IllegalArgumentException error) {
                throw new IOException("Datos inconsistentes en reservas.tsv. " + error.getMessage(), error);
            }
            return List.copyOf(cargadas);
        }
    }

    private static void validar(List<Reserva> lista) {
        Set<UUID> ids = new HashSet<>();
        Set<Reserva.Horario> horarios = new HashSet<>();
        for (Reserva reserva : lista) {
            if (!ids.add(reserva.id())) {
                throw new IllegalArgumentException("Hay un identificador de reserva repetido.");
            }
            if (!horarios.add(reserva.horario())) {
                throw new IllegalArgumentException("La cancha ya está reservada para esa fecha y turno.");
            }
        }
    }

    @Override
    public void close() throws IOException {
        bloqueo.close();
    }
}
