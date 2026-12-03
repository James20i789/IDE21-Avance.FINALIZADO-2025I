package ide21;

import java.io.BufferedReader;
import java.io.Console;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public final class Aplicacion {
    private final Console consola = System.console();
    private final BufferedReader entrada = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

    public static void main(String[] args) {
        int estado = new Aplicacion().ejecutar(args);
        if (estado != 0) {
            System.exit(estado);
        }
    }

    private int ejecutar(String[] args) {
        if (args.length == 1 && "--help".equals(args[0])) {
            System.out.println("""
                    IDE21 · Reservas de canchas
                    Uso: java -jar ide21-reservas.jar [--importar-legacy archivo]
                    Define IDE21_USUARIO e IDE21_PASSWORD para iniciar sesión.
                    IDE21_DATOS indica el directorio de datos (por defecto: datos-ide21).
                    """);
            return 0;
        }
        boolean importar = args.length == 2 && "--importar-legacy".equals(args[0]);
        if (args.length != 0 && !importar) {
            System.err.println("Argumentos inválidos. Usa --help para consultar las opciones.");
            return 2;
        }
        String usuario = System.getenv("IDE21_USUARIO");
        String clave = System.getenv("IDE21_PASSWORD");
        if (usuario == null || usuario.isBlank() || clave == null || clave.isBlank()) {
            System.err.println("Configura IDE21_USUARIO e IDE21_PASSWORD antes de iniciar.");
            return 2;
        }
        try {
            if (!autenticar(usuario, clave)) {
                System.err.println("Acceso denegado.");
                return 1;
            }
            String ruta = System.getenv("IDE21_DATOS");
            Path directorio = Path.of(ruta == null || ruta.isBlank() ? "datos-ide21" : ruta);
            try (ReservasArchivo archivo = ReservasArchivo.abrir(directorio)) {
                if (importar) {
                    if (!archivo.listar().isEmpty()) {
                        throw new IllegalArgumentException("La importación requiere un registro de reservas vacío.");
                    }
                    List<Reserva> reservas = ImportadorVenta.leer(Path.of(args[1]));
                    archivo.guardar(reservas);
                    System.out.println("Reservas importadas: " + reservas.size());
                } else {
                    menu(archivo);
                }
            }
            return 0;
        } catch (IOException | IllegalArgumentException error) {
            System.err.println("Error: " + error.getMessage());
            return 2;
        }
    }

    private boolean autenticar(String usuario, String clave) throws IOException {
        byte[] esperada = clave.getBytes(StandardCharsets.UTF_8);
        try {
            for (int intento = 0; intento < 3; intento++) {
                String nombre = leer("Usuario: ");
                char[] escrita = consola == null ? leer("Contraseña: ").toCharArray()
                        : consola.readPassword("%s", "Contraseña: ");
                if (escrita == null) {
                    return false;
                }
                var utf8 = StandardCharsets.UTF_8.encode(CharBuffer.wrap(escrita));
                byte[] recibida = new byte[utf8.remaining()];
                utf8.get(recibida);
                boolean coincide = MessageDigest.isEqual(esperada, recibida);
                Arrays.fill(utf8.array(), (byte) 0);
                Arrays.fill(recibida, (byte) 0);
                Arrays.fill(escrita, '\0');
                if (coincide && usuario.equals(nombre)) {
                    return true;
                }
                System.out.println("Credenciales incorrectas.");
            }
            return false;
        } catch (EOFException fin) {
            return false;
        } finally {
            Arrays.fill(esperada, (byte) 0);
        }
    }

    private void menu(ReservasArchivo archivo) throws IOException {
        System.out.println("Unión Grass Sintetic · Reservas de canchas");
        try {
            while (true) {
                System.out.println("""

                        1. Crear reservas
                        2. Listar reservas
                        3. Actualizar reserva
                        4. Eliminar reserva
                        5. Salir""");
                try {
                    switch (leer("Opción: ").strip()) {
                        case "1" -> crear(archivo);
                        case "2" -> listar(archivo.listar());
                        case "3" -> cambiar(archivo, false);
                        case "4" -> cambiar(archivo, true);
                        case "5" -> {
                            return;
                        }
                        default -> System.out.println("Opción inválida. Elige un número del 1 al 5.");
                    }
                } catch (IllegalArgumentException error) {
                    System.out.println(error.getMessage());
                }
            }
        } catch (EOFException fin) {
            System.out.println("\nEntrada finalizada.");
        }
    }

    private void crear(ReservasArchivo archivo) throws IOException {
        int cantidad;
        try {
            cantidad = Integer.parseInt(leer("Número de reservas: ").strip());
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Ingresa un número entero positivo.");
        }
        if (cantidad < 1) {
            throw new IllegalArgumentException("Ingresa un número entero positivo.");
        }
        List<Reserva> cambios = new ArrayList<>(archivo.listar());
        for (int i = 0; i < cantidad; i++) {
            System.out.println("Reserva " + (i + 1) + " de " + cantidad);
            String nombre = leer("Nombre del estudiante: ");
            String codigo = leer("Código del estudiante: ");
            cambios.add(leerReserva(UUID.randomUUID(), nombre, codigo));
        }
        archivo.guardar(cambios);
        System.out.println("Reservas registradas: " + cantidad);
    }

    private void listar(List<Reserva> reservas) {
        if (reservas.isEmpty()) {
            System.out.println("No hay reservas registradas.");
            return;
        }
        System.out.println("ID | Estudiante | Código | Cancha | Turno | Fecha");
        for (Reserva reserva : reservas) {
            System.out.printf("%s | %s | %s | %s | %s | %s%n",
                    reserva.id(), reserva.nombre(), reserva.codigo(), reserva.cancha(),
                    reserva.turno().etiqueta, reserva.fechaVisible());
        }
    }

    private void cambiar(ReservasArchivo archivo, boolean eliminar) throws IOException {
        UUID id;
        try {
            id = UUID.fromString(leer("Identificador de la reserva: ").strip());
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("Ingresa un identificador de la lista de reservas.");
        }
        List<Reserva> cambios = new ArrayList<>(archivo.listar());
        for (int i = 0; i < cambios.size(); i++) {
            Reserva actual = cambios.get(i);
            if (actual.id().equals(id)) {
                if (eliminar) {
                    cambios.remove(i);
                } else {
                    String nombre = leer("Nuevo nombre del estudiante: ");
                    cambios.set(i, leerReserva(id, nombre, actual.codigo()));
                }
                archivo.guardar(cambios);
                System.out.println(eliminar ? "Reserva eliminada." : "Reserva actualizada.");
                return;
            }
        }
        System.out.println("Reserva no encontrada.");
    }

    private Reserva leerReserva(UUID id, String nombre, String codigo) throws IOException {
        String cancha = leer("Cancha: ");
        String turno = leer("Turno (Mañana/Noche): ");
        String fecha = leer("Fecha (dd/MM/aaaa): ");
        return new Reserva(id, nombre, codigo, cancha, Reserva.Turno.leer(turno), Reserva.leerFecha(fecha));
    }

    private String leer(String mensaje) throws IOException {
        String linea;
        if (consola == null) {
            System.out.print(mensaje);
            System.out.flush();
            linea = entrada.readLine();
        } else {
            linea = consola.readLine("%s", mensaje);
        }
        if (linea == null) {
            throw new EOFException();
        }
        return linea;
    }
}
