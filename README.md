# Proyecto base IDE21 · Parte 2

Aplicación de consola en Java para gestionar las reservas de canchas de Unión Grass Sintetic.

- Inicia sesión con credenciales configuradas por el operador.
- Registra una o varias reservas, y permite listarlas, actualizarlas y eliminarlas por identificador.
- Valida las fechas y los turnos de mañana y noche, y evita reservar la misma cancha en el mismo horario.
- Guarda las reservas entre sesiones e importa registros válidos del archivo original `venta.txt`.

## Uso

Descarga el JAR desde [Versiones de GitHub](https://github.com/James20i789/IDE21-Avance.FINALIZADO-2025I/releases/latest). Requiere Java 21.

```bash
export IDE21_USUARIO=operador
read -rsp 'Contraseña para la aplicación: ' IDE21_PASSWORD
echo
export IDE21_PASSWORD
java -jar ide21-reservas.jar
```

Los datos se guardan en `datos-ide21/`. Usa `IDE21_DATOS` para elegir otra carpeta. Para importar tus reservas en un registro vacío, agrega `--importar-legacy venta.txt` al comando.

Para compilar y ejecutar las pruebas desde el código, usa `bash scripts/verificar.sh` con un JDK 21. El JAR y su suma SHA-256 quedan en `dist/`.

## Autor

<table>
  <tr>
    <td align="center" valign="middle" width="120">
      <a href="https://github.com/James20i789"><img src="https://avatars.githubusercontent.com/u/197356014?v=4" width="92" height="92" alt="Retrato de James Rios"></a>
    </td>
    <td valign="middle">
      <strong>James Rios</strong> <code>@author JamesRios</code><br>
      Desarrollador de software en formación y autor de <strong>Proyecto base IDE21 · Parte 2</strong>.<br><br>
      <a href="https://github.com/James20i789">@James20i789</a> · <a href="https://www.instagram.com/jamechouu.rs__/">Instagram</a> · <a href="https://web.facebook.com/james.alfredo.3979489/">Facebook</a>
    </td>
  </tr>
</table>

<sub>© 2026 James Rios</sub>

---

<div align="center">

⭐ Si este proyecto te resulta útil, no olvides dejar una estrella en el repositorio.

</div>
