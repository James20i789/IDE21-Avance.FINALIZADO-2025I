package ide21;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PruebasIntegracion {
    private static final String USUARIO = "operador-prueba";
    private static final String CLAVE = "contraseña-solo-para-pruebas";
    private static final String SESION = USUARIO + "\n" + CLAVE + "\n";
    private static final Pattern ID = Pattern.compile("([0-9a-f-]{36}) \\| Ana María");
    private final Path temporal;

    private PruebasIntegracion(Path temporal) {
        this.temporal = temporal;
    }

    public static void main(String[] args) throws Exception {
        var pruebas = new PruebasIntegracion(Path.of(args[0]));
        pruebas.ayudaYAcceso();
        pruebas.cicloDeVida();
        pruebas.loteYFinDeEntrada();
        pruebas.importacion();
        pruebas.bloqueoYEscrituraFallida();
        pruebas.almacenDañado();
        System.out.println("Pruebas de integración correctas.");
    }

    private void ayudaYAcceso() throws Exception {
        Path datos = temporal.resolve("acceso");
        ejecutar(datos, "", false, "--help").exigir(0, "Uso:");
        ejecutar(datos, "", false, "--desconocido").exigir(2, "Argumentos inválidos.");
        ejecutar(datos, "", false).exigir(2, "Configura IDE21_USUARIO");
        ejecutar(datos, "x\ny\n".repeat(3) + SESION + "2\n", true).exigir(1, "Acceso denegado.");
        ejecutar(datos, USUARIO + "\n", true).exigir(1, "Acceso denegado.");
        exigir(!Files.exists(datos), "Una sesión sin acceso creó el directorio de datos.");
    }

    private void cicloDeVida() throws Exception {
        Path datos = temporal.resolve("ciclo de vida");
        Resultado creacion = iniciar(datos, """
                no es una opción
                1
                cero
                1
                0
                1
                2
                Ana María
                A-01
                Cancha Norte
                Mañana
                29/02/2028
                Ana María
                A-01
                Cancha Norte
                Noche
                29/02/2028
                2
                5
                """);
        creacion.exigir(0, "Opción inválida.", "Ingresa un número entero positivo.", "Reservas registradas: 2");
        Matcher ids = ID.matcher(creacion.salida());
        exigir(ids.find(), "No se listó el primer identificador.");
        String primero = ids.group(1);
        exigir(ids.find(), "No se listó el segundo identificador.");
        String segundo = ids.group(1);
        exigir(!primero.equals(segundo), "Dos reservas del mismo estudiante comparten identificador.");

        iniciar(datos, "2\n5\n").exigir(0, primero, segundo, "Cancha Norte | Mañana | 29/02/2028");
        byte[] anterior = Files.readAllBytes(datos.resolve("reservas.tsv"));
        iniciar(datos, "1\n1\nLuis\nL-1\nCANCHA   NORTE\nmanana\n29/02/2028\n5\n")
                .exigir(0, "La cancha ya está reservada");
        iniciar(datos, "1\n1\nLuis\nL-1\nCancha 3\nNoche\n29/02/2027\n5\n")
                .exigir(0, "Ingresa una fecha válida");
        iniciar(datos, "1\n1\nLuis\nL-1\nCancha 3\nTarde\n28/02/2027\n5\n")
                .exigir(0, "El turno debe ser Mañana o Noche");
        iniciar(datos, "1\n1\n   \nL-1\nCancha 3\nNoche\n28/02/2027\n5\n")
                .exigir(0, "El nombre requiere texto");
        iniciar(datos, "3\n" + primero + "\nAna Actualizada\nCancha Norte\nNoche\n29/02/2028\n5\n")
                .exigir(0, "La cancha ya está reservada");
        exigir(Arrays.equals(anterior, Files.readAllBytes(datos.resolve("reservas.tsv"))),
                "Los cambios rechazados modificaron el archivo.");

        iniciar(datos, "3\ninválido\n4\n" + UUID.randomUUID()
                + "\n3\n" + primero + "\nAna Actualizada\nCancha Sur\nMañana\n01/03/2028\n5\n")
                .exigir(0, "Ingresa un identificador", "Reserva no encontrada.", "Reserva actualizada.");
        iniciar(datos, "2\n4\n" + segundo + "\n5\n")
                .exigir(0, primero + " | Ana Actualizada | A-01 | Cancha Sur", "Reserva eliminada.");
        Resultado finalizado = iniciar(datos, "2\n5\n");
        finalizado.exigir(0, primero);
        exigir(!finalizado.salida().contains(segundo), "La reserva eliminada volvió tras reiniciar.");
        iniciar(datos, "4\n" + primero + "\n5\n").exigir(0, "Reserva eliminada.");
        iniciar(datos, "2\n5\n").exigir(0, "No hay reservas registradas.");
    }

    private void loteYFinDeEntrada() throws Exception {
        Path datos = temporal.resolve("lote");
        iniciar(datos, "1\n2\nAna\nA-1\nCancha 1\nMañana\n01/06/2028\n")
                .exigir(0, "Entrada finalizada.");
        exigir(!Files.exists(datos.resolve("reservas.tsv")), "Un lote incompleto creó el archivo de reservas.");
        iniciar(datos, "1\n2\nAna\nA-1\nCancha 1\nMañana\n01/06/2028\n"
                + "Luis\nL-1\nCancha 1\nMañana\n01/06/2028\n5\n").exigir(0, "La cancha ya está reservada");
        exigir(!Files.exists(datos.resolve("reservas.tsv")), "Un lote con conflicto dejó reservas parciales.");

        StringBuilder lote = new StringBuilder("1\n101\n");
        for (int cancha = 1; cancha <= 101; cancha++) {
            lote.append("Ana\nA-1\nCancha ").append(cancha).append("\nMañana\n01/06/2028\n");
        }
        iniciar(datos, lote.append("5\n").toString()).exigir(0, "Reservas registradas: 101");
        iniciar(datos, "2\n").exigir(0, "Cancha 101 | Mañana | 01/06/2028", "Entrada finalizada.");
        exigir(Files.readAllLines(datos.resolve("reservas.tsv")).size() == 102, "Se perdieron registros del lote.");
    }

    private void importacion() throws Exception {
        Path datos = temporal.resolve("importado");
        Path origen = temporal.resolve("venta.txt");
        String registro = "Reserva{nombre='Ana O'Neil', codigo='A-1', cancha='Cancha Sur', turno='Mañana', fecha='29/02/2028'}\n";
        Files.writeString(origen, registro + "línea inválida\n");
        ejecutar(datos, SESION, true, "--importar-legacy", origen.toString()).exigir(2, "línea 2");
        exigir(!Files.exists(datos.resolve("reservas.tsv")), "La importación inválida escribió datos parciales.");
        Files.writeString(origen, registro + registro);
        ejecutar(datos, SESION, true, "--importar-legacy", origen.toString()).exigir(2, "La cancha ya está reservada");
        exigir(!Files.exists(datos.resolve("reservas.tsv")), "La importación duplicada escribió datos parciales.");
        Files.writeString(origen, registro.replace("O'Neil", "O'Neil', codigo='ambiguo"));
        ejecutar(datos, SESION, true, "--importar-legacy", origen.toString()).exigir(2, "Registro ambiguo");
        Files.writeString(origen, registro);
        ejecutar(datos, SESION, true, "--importar-legacy", origen.toString()).exigir(0, "Reservas importadas: 1");
        iniciar(datos, "2\n5\n").exigir(0, "Ana O'Neil | A-1 | Cancha Sur | Mañana | 29/02/2028");
        ejecutar(datos, SESION, true, "--importar-legacy", origen.toString()).exigir(2, "registro de reservas vacío");
        exigir(registro.equals(Files.readString(origen)), "La importación modificó el archivo original.");
    }

    private void bloqueoYEscrituraFallida() throws Exception {
        Path datos = temporal.resolve("ocupado");
        Path archivo = datos.resolve("reservas.tsv");
        try (ReservasArchivo sesion = ReservasArchivo.abrir(datos)) {
            iniciar(datos, "2\n5\n").exigir(2, "Ya hay otra sesión abierta");
            Files.createDirectory(archivo);
            Reserva reserva = new Reserva(UUID.randomUUID(), "Ana", "A-1",
                    "Cancha Sur", Reserva.Turno.MANANA, LocalDate.of(2028, 2, 29));
            try {
                sesion.guardar(List.of(reserva));
                throw new AssertionError("La escritura sobre un directorio debió fallar.");
            } catch (IOException esperado) {
                exigir(sesion.listar().isEmpty(), "El estado avanzó pese al fallo de escritura.");
                exigir(Files.isDirectory(archivo), "La operación reemplazó el destino inválido.");
            }
            try (var archivos = Files.list(datos)) {
                exigir(archivos.noneMatch(ruta -> ruta.getFileName().toString().endsWith(".tmp")),
                        "Quedó un archivo temporal tras fallar el reemplazo.");
            }
            Files.delete(archivo);
        }
        iniciar(datos, "2\n5\n").exigir(0, "No hay reservas registradas.");
    }

    private void almacenDañado() throws Exception {
        Path datos = Files.createDirectory(temporal.resolve("dañado"));
        Path archivo = datos.resolve("reservas.tsv");
        String corrupto = "IDE21\t1\nregistro incompleto\n";
        Files.writeString(archivo, corrupto);
        iniciar(datos, "1\n5\n").exigir(2, "Registro inválido en reservas.tsv, línea 2.");
        exigir(corrupto.equals(Files.readString(archivo)), "Se sobrescribió un archivo dañado.");
    }

    private Resultado iniciar(Path datos, String comandos) throws Exception {
        return ejecutar(datos, SESION + comandos, true);
    }

    private Resultado ejecutar(Path datos, String entrada, boolean conCredenciales, String... args) throws Exception {
        Path entradaArchivo = temporal.resolve("entrada.txt");
        Path salidaArchivo = temporal.resolve("salida.txt");
        Files.writeString(entradaArchivo, entrada);
        List<String> comando = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-jar", temporal.resolve("ide21-reservas.jar").toString()));
        comando.addAll(List.of(args));
        ProcessBuilder lanzador = new ProcessBuilder(comando).redirectErrorStream(true)
                .redirectInput(entradaArchivo.toFile()).redirectOutput(salidaArchivo.toFile());
        Map<String, String> entorno = lanzador.environment();
        entorno.remove("IDE21_USUARIO");
        entorno.remove("IDE21_PASSWORD");
        entorno.put("IDE21_DATOS", datos.toString());
        if (conCredenciales) {
            entorno.put("IDE21_USUARIO", USUARIO);
            entorno.put("IDE21_PASSWORD", CLAVE);
        }
        Process proceso = lanzador.start();
        if (!proceso.waitFor(10, TimeUnit.SECONDS)) {
            proceso.destroyForcibly();
            throw new AssertionError("El JAR se bloqueó con la entrada de prueba.");
        }
        return new Resultado(proceso.exitValue(), Files.readString(salidaArchivo, StandardCharsets.UTF_8));
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }

    private record Resultado(int estado, String salida) {
        void exigir(int esperado, String... mensajes) {
            PruebasIntegracion.exigir(estado == esperado, "Estado esperado " + esperado + ". Salida:\n" + salida);
            for (String mensaje : mensajes) {
                PruebasIntegracion.exigir(salida.contains(mensaje), "Falta «" + mensaje + "» en:\n" + salida);
            }
            PruebasIntegracion.exigir(!salida.contains(CLAVE), "La contraseña apareció en la salida.");
        }
    }
}
