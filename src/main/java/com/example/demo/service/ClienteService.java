package com.example.demo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.entity.Cliente;
import com.example.demo.exception.BadRequestException;
import com.example.demo.repository.ClienteRepository;

@Service
public class ClienteService {

    @Autowired
    private ClienteRepository repository;

    public List<Cliente> listar() {
        return repository.findAll();
    }

    public Cliente buscarPorId(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Transactional
    public Cliente guardar(Cliente cliente) {
        if (cliente.getIdentificacion() != null) {
            String doc = cliente.getIdentificacion().trim();
            cliente.setIdentificacion(doc);
            Optional<Cliente> existente = repository.buscarPorIdentificacion(doc);
            if (existente.isPresent() && (cliente.getId() == null || !existente.get().getId().equals(cliente.getId()))) {
                throw new BadRequestException("Ya existe un cliente registrado con la identificación '" + doc + "'.");
            }
        }
        return repository.save(cliente);
    }

    @Transactional
    public void eliminar(Long id) {
        repository.deleteById(id);
    }

    public Optional<Cliente> buscarPorIdentificacion(String identificacion) {
        return repository.buscarPorIdentificacion(identificacion);
    }

    public List<Cliente> buscarPorTipo(String tipo) {
        return repository.buscarPorTipo(tipo);
    }

    public Optional<Cliente> buscarPorEmail(String email) {
        return repository.buscarPorEmail(email);
    }
}
