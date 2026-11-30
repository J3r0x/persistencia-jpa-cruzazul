package ec.ups.cruzazul;

import ec.ups.cruzazul.dao.RepositorioJpa;
import ec.ups.cruzazul.modelo.Cliente;
import ec.ups.cruzazul.modelo.Producto;
import ec.ups.cruzazul.modelo.Sucursal;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Menú de consola para hacer el CRUD de productos, clientes y sucursales
 * y ejecutar las tres consultas JPQL sobre los mismos datos.
 */
public class CrudConsola {

    private final Scanner in = new Scanner(System.in, StandardCharsets.UTF_8);
    private final EntityManager em;
    private final RepositorioJpa<Producto> productos;
    private final RepositorioJpa<Cliente> clientes;
    private final RepositorioJpa<Sucursal> sucursales;

    CrudConsola(EntityManager em) {
        this.em = em;
        this.productos = new RepositorioJpa<>(em, Producto.class);
        this.clientes = new RepositorioJpa<>(em, Cliente.class);
        this.sucursales = new RepositorioJpa<>(em, Sucursal.class);
    }

    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("cruzazulPU",
                Map.of("eclipselink.logging.level.sql", System.getProperty("sql.log", "OFF"),
                        "eclipselink.logging.level", "SEVERE"));   // los errores esperados se explican en consola
        EntityManager em = emf.createEntityManager();
        Main.cargarDatos(em);
        em.clear();
        new CrudConsola(em).menuPrincipal();
        em.close();
        emf.close();
    }

    private void menuPrincipal() {
        while (true) {
            System.out.println("""

                    ===== Farmacias Cruz Azul: CRUD con JPA =====
                    1. Productos
                    2. Clientes
                    3. Sucursales
                    4. Consultas JPQL
                    0. Salir""");
            String op = leer("Opción");
            switch (op) {
                case "1" -> menuProductos();
                case "2" -> menuClientes();
                case "3" -> menuSucursales();
                case "4" -> {
                    Main.consulta1ProductosMasVendidos(em);
                    Main.consulta2ClientesConPuntos(em);
                    Main.consulta3ProductosEnPromocion(em);
                }
                case "0", "" -> { return; }
                default -> System.out.println("Opción no válida.");
            }
        }
    }

    private String submenu(String titulo) {
        System.out.println("\n--- " + titulo + " ---\n1. Listar  2. Buscar por id  3. Crear  4. Actualizar  5. Eliminar  0. Volver");
        return leer("Opción");
    }

    private void menuProductos() {
        while (true) {
            switch (submenu("Productos")) {
                case "1" -> listar(productos.listar());
                case "2" -> System.out.println(productos.buscar(leerId()).map(Object::toString).orElse("No existe."));
                case "3" -> intentar(() -> {
                    Producto p = new Producto(leer("Código de barras (13 dígitos)"), leer("Nombre"),
                            new BigDecimal(leer("Precio")), leer("¿Requiere receta? (s/n)").equalsIgnoreCase("s"));
                    System.out.println("Creado: " + productos.crear(p));
                });
                case "4" -> productos.buscar(leerId()).ifPresentOrElse(p -> intentar(() -> {
                    String nombre = leer("Nuevo nombre (Enter para dejar \"" + p.getNombre() + "\")");
                    String precio = leer("Nuevo precio (Enter para dejar " + p.getPrecio() + ")");
                    if (!nombre.isBlank()) p.setNombre(nombre);
                    if (!precio.isBlank()) p.setPrecio(new BigDecimal(precio));
                    System.out.println("Actualizado: " + productos.actualizar(p));
                }), () -> System.out.println("No existe."));
                case "5" -> eliminar(productos, "producto");
                default -> { return; }
            }
        }
    }

    private void menuClientes() {
        while (true) {
            switch (submenu("Clientes")) {
                case "1" -> listar(clientes.listar());
                case "2" -> System.out.println(clientes.buscar(leerId()).map(Object::toString).orElse("No existe."));
                case "3" -> {
                    Cliente c = new Cliente(leer("Cédula (10 dígitos)"), leer("Nombres"), leer("Apellidos"), leer("Correo"));
                    intentar(() -> System.out.println("Creado: " + clientes.crear(c)));
                }
                case "4" -> clientes.buscar(leerId()).ifPresentOrElse(c -> {
                    String correo = leer("Nuevo correo (Enter para dejar " + c.getEmail() + ")");
                    if (!correo.isBlank()) c.setEmail(correo);
                    intentar(() -> System.out.println("Actualizado: " + clientes.actualizar(c)));
                }, () -> System.out.println("No existe."));
                case "5" -> eliminar(clientes, "cliente");
                default -> { return; }
            }
        }
    }

    private void menuSucursales() {
        while (true) {
            switch (submenu("Sucursales")) {
                case "1" -> listar(sucursales.listar());
                case "2" -> System.out.println(sucursales.buscar(leerId()).map(Object::toString).orElse("No existe."));
                case "3" -> {
                    Sucursal s = new Sucursal(leer("Código (ej. UIO-04)"), leer("Nombre"), leer("Ciudad"));
                    intentar(() -> System.out.println("Creada: " + sucursales.crear(s)));
                }
                case "4" -> sucursales.buscar(leerId()).ifPresentOrElse(s -> {
                    String nombre = leer("Nuevo nombre (Enter para dejar \"" + s.getNombre() + "\")");
                    if (!nombre.isBlank()) s.setNombre(nombre);
                    intentar(() -> System.out.println("Actualizada: " + sucursales.actualizar(s)));
                }, () -> System.out.println("No existe."));
                case "5" -> eliminar(sucursales, "sucursal");
                default -> { return; }
            }
        }
    }

    private void eliminar(RepositorioJpa<?> repo, String nombre) {
        Long id = leerId();
        intentar(() -> System.out.println(repo.eliminar(id) ? "Eliminado." : "No existe."));
    }

    /** Muestra el error de la base (por ejemplo, una clave foránea) sin cerrar el programa. */
    private void intentar(Runnable accion) {
        try {
            accion.run();
        } catch (PersistenceException e) {
            System.out.println("No se pudo completar: el registro está en uso o viola una restricción de la base "
                    + "(por ejemplo, tiene ventas asociadas o el código ya existe).");
        } catch (NumberFormatException e) {
            System.out.println("Número no válido.");
        }
    }

    private static void listar(List<?> filas) {
        filas.forEach(System.out::println);
        System.out.println("(" + filas.size() + " registros)");
    }

    private Long leerId() {
        try {
            return Long.parseLong(leer("Id"));
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private String leer(String etiqueta) {
        System.out.print(etiqueta + ": ");
        return in.hasNextLine() ? in.nextLine().trim() : "";
    }
}
