package com.example.demo.config;

import com.example.demo.entity.Categoria;
import com.example.demo.entity.Cliente;
import com.example.demo.entity.Producto;
import com.example.demo.entity.Rol;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.CategoriaRepository;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.ProductoRepository;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // 1. Inicializar Usuario Administrador por defecto
        if (!usuarioRepository.existsByUsername("admin")) {
            Usuario admin = new Usuario();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setEmail("admin@raee.com");
            admin.setRol(Rol.ROLE_ADMIN);
            admin.setActivo(true);
            usuarioRepository.save(admin);
            System.out.println(">>> [SECURITY] Usuario Administrador inicializado: admin / admin123");
        }

        // 2. Inicializar Usuario Vendedor por defecto
        if (!usuarioRepository.existsByUsername("vendedor")) {
            Usuario vendedor = new Usuario();
            vendedor.setUsername("vendedor");
            vendedor.setPassword(passwordEncoder.encode("vendedor123"));
            vendedor.setEmail("vendedor@raee.com");
            vendedor.setRol(Rol.ROLE_VENDEDOR);
            vendedor.setActivo(true);
            usuarioRepository.save(vendedor);
            System.out.println(">>> [SECURITY] Usuario Vendedor inicializado: vendedor / vendedor123");
        }

        // 3. Inicializar Categorías y Productos RAEE de muestra (si la BD está vacía) para demostrar paginación
        if (categoriaRepository.count() == 0 && productoRepository.count() == 0) {
            Categoria computo = crearCategoria("Equipos de Cómputo", "Laptops, PCs de escritorio y estaciones de trabajo");
            Categoria redes = crearCategoria("Redes y Telecomunicaciones", "Switches, routers, puntos de acceso y patch panels");
            Categoria perifericos = crearCategoria("Periféricos y Monitores", "Monitores LCD/LED, teclados, impresoras y escáneres");
            Categoria energia = crearCategoria("Energía y Respaldo", "UPS, estabilizadores y fuentes de poder");

            List<Producto> muestra = List.of(
                    crearProducto("Laptop Latitude 5420", "Dell", "5420", "OPERATIVO", 1450.0, 4, computo),
                    crearProducto("Switch Catalyst 2960-X 24P", "Cisco", "WS-C2960X", "OPERATIVO", 890.0, 3, redes),
                    crearProducto("Monitor LED 24 Full HD", "LG", "24MK430H", "OPERATIVO", 320.0, 7, perifericos),
                    crearProducto("PC OptiPlex 7080 SFF", "Dell", "7080", "RECIBIDO", 980.0, 5, computo),
                    crearProducto("UPS Smart 1500VA", "APC", "SMT1500I", "EN_MANTENIMIENTO", 640.0, 2, energia),
                    crearProducto("Router MikroTik RB3011", "MikroTik", "RB3011UiAS", "OPERATIVO", 410.0, 6, redes),
                    crearProducto("Impresora Láser M404dn", "HP", "LaserJet Pro", "RECIBIDO", 520.0, 2, perifericos),
                    crearProducto("ThinkPad T14 Gen 2", "Lenovo", "T14-G2", "OPERATIVO", 1620.0, 3, computo),
                    crearProducto("Access Point UniFi AC Pro", "Ubiquiti", "UAP-AC-PRO", "OPERATIVO", 295.0, 8, redes),
                    crearProducto("Fuente Modular 650W 80+ Bronze", "Corsair", "CX650M", "RECIBIDO", 180.0, 5, energia),
                    crearProducto("Monitor UltraSharp 27 QHD", "Dell", "U2722D", "EN_MANTENIMIENTO", 760.0, 1, perifericos),
                    crearProducto("Workstation Z2 G5 Tower", "HP", "Z2-G5", "BAJA", 350.0, 1, computo)
            );
            productoRepository.saveAll(muestra);
            System.out.println(">>> [SEED] 12 productos RAEE iniciales cargados en 4 categorías para paginación.");
        }

        // 4. Inicializar Clientes de muestra si está vacío
        if (clienteRepository.count() == 0) {
            Cliente c1 = new Cliente();
            c1.setNombre("EcoRecicla Perú SAC");
            c1.setIdentificacion("20601234567");
            c1.setEmail("contacto@ecorecicla.pe");
            c1.setTelefono("014458899");
            c1.setTipo("JURIDICO");

            Cliente c2 = new Cliente();
            c2.setNombre("María Fernanda Rojas");
            c2.setIdentificacion("70458912");
            c2.setEmail("mrojas@upn.pe");
            c2.setTelefono("987654321");
            c2.setTipo("NATURAL");

            clienteRepository.saveAll(List.of(c1, c2));
        }
    }

    private Categoria crearCategoria(String nombre, String descripcion) {
        Categoria c = new Categoria();
        c.setNombre(nombre);
        c.setDescripcion(descripcion);
        return categoriaRepository.save(c);
    }

    private Producto crearProducto(String nombre, String marca, String modelo, String estado,
                                   Double precio, Integer stock, Categoria categoria) {
        Producto p = new Producto();
        p.setNombre(nombre);
        p.setMarca(marca);
        p.setModelo(modelo);
        p.setEstado(estado);
        p.setPrecio(precio);
        p.setStock(stock);
        p.setCategoria(categoria);
        return p;
    }
}
