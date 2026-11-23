package com.example.demo.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.entity.Cliente;
import com.example.demo.entity.DetalleVenta;
import com.example.demo.entity.Producto;
import com.example.demo.entity.Venta;
import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.ProductoRepository;
import com.example.demo.repository.VentaRepository;

@Service
public class VentaService {

    @Autowired
    private VentaRepository repository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ProductoRepository productoRepository;

    public List<Venta> listar() {
        return repository.findAll();
    }

    public Venta buscarPorId(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Transactional
    public Venta guardar(Venta venta) {
        if (venta.getCliente() == null || venta.getCliente().getId() == null) {
            throw new BadRequestException("Debe seleccionar un cliente válido para registrar la venta.");
        }

        Cliente clienteBD = clienteRepository.findById(venta.getCliente().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con ID: " + venta.getCliente().getId()));
        venta.setCliente(clienteBD);

        if (venta.getDetalles() == null || venta.getDetalles().isEmpty()) {
            throw new BadRequestException("La venta debe incluir al menos un producto en el detalle.");
        }

        boolean esNuevaVenta = (venta.getId() == null);
        double totalCalculado = 0.0;

        for (DetalleVenta detalle : venta.getDetalles()) {
            if (detalle.getProducto() == null || detalle.getProducto().getId() == null) {
                throw new BadRequestException("Todos los ítems del detalle deben referenciar un producto válido.");
            }
            if (detalle.getCantidad() == null || detalle.getCantidad() <= 0) {
                throw new BadRequestException("La cantidad de cada producto debe ser mayor a cero.");
            }

            Producto productoBD = productoRepository.findById(detalle.getProducto().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con ID: " + detalle.getProducto().getId()));

            if (esNuevaVenta) {
                int stockActual = productoBD.getStock() != null ? productoBD.getStock() : 0;
                if (stockActual < detalle.getCantidad()) {
                    throw new BadRequestException(
                            "Stock insuficiente para '" + productoBD.getNombre()
                                    + "'. Disponible: " + stockActual + ", solicitado: " + detalle.getCantidad()
                    );
                }
                productoBD.setStock(stockActual - detalle.getCantidad());
                productoRepository.save(productoBD);
            }

            detalle.setVenta(venta);
            detalle.setProducto(productoBD);
            double precioUnitario = detalle.getPrecioUnitario() != null
                    ? detalle.getPrecioUnitario()
                    : (productoBD.getPrecio() != null ? productoBD.getPrecio() : 0.0);
            detalle.setPrecioUnitario(precioUnitario);
            detalle.setSubtotal(precioUnitario * detalle.getCantidad());
            totalCalculado += detalle.getSubtotal();
        }

        venta.setTotal(totalCalculado);
        return repository.save(venta);
    }

    @Transactional
    public void eliminar(Long id) {
        Venta venta = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con ID: " + id));

        // Restaurar stock de los productos vendidos al anular la venta
        if (venta.getDetalles() != null) {
            for (DetalleVenta detalle : venta.getDetalles()) {
                if (detalle.getProducto() != null && detalle.getProducto().getId() != null) {
                    productoRepository.findById(detalle.getProducto().getId()).ifPresent(producto -> {
                        int stockActual = producto.getStock() != null ? producto.getStock() : 0;
                        producto.setStock(stockActual + (detalle.getCantidad() != null ? detalle.getCantidad() : 0));
                        productoRepository.save(producto);
                    });
                }
            }
        }

        repository.delete(venta);
    }

    public List<Venta> buscarPorCliente(Long clienteId) {
        return repository.buscarPorCliente(clienteId);
    }

    public List<Venta> buscarPorEstado(String estado) {
        return repository.buscarPorEstado(estado);
    }
}
