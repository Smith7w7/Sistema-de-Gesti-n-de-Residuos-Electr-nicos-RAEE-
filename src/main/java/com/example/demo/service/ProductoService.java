package com.example.demo.service;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.example.demo.dto.PageResponse;
import com.example.demo.entity.Producto;
import com.example.demo.repository.ProductoRepository;

@Service
public class ProductoService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "nombre", "marca", "modelo", "estado", "precio", "stock", "fechaRegistro"
    );

    @Autowired
    private ProductoRepository repository;

    public List<Producto> listar() {
        return repository.findAll();
    }

    public PageResponse<Producto> listarPaginado(
            int page,
            int size,
            String sortBy,
            String sortDir,
            String search,
            String estado) {

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        String safeSortBy = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "id";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortBy));

        String cleanSearch = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        String cleanEstado = (estado != null && !estado.trim().isEmpty()) ? estado.trim() : null;

        Page<Producto> resultPage = repository.buscarPaginado(cleanSearch, cleanEstado, pageable);
        return PageResponse.from(resultPage);
    }

    public Producto guardar(Producto producto) {
        return repository.save(producto);
    }

    public void eliminar(Long id) {
        repository.deleteById(id);
    }

    public Producto buscarPorId(Long id) {
        return repository.findById(id).orElse(null);
    }

    public List<Producto> buscarPorEstado(String estado) {
        return repository.buscarPorEstado(estado);
    }

    public List<Producto> buscarPorCategoria(String nombreCat) {
        return repository.buscarPorCategoria(nombreCat);
    }

    public List<Producto> buscarPorEstadoYMarca(String estado, String marca) {
        return repository.buscarPorEstadoYMarca(estado, marca);
    }

    public List<Producto> buscarPorRangoPrecio(Double min, Double max) {
        return repository.buscarPorRangoPrecio(min, max);
    }
}
