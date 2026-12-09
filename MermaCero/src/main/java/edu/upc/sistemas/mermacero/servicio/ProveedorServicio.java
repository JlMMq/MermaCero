package edu.upc.sistemas.mermacero.servicio;

import edu.upc.sistemas.mermacero.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.mermacero.modelo.Proveedor;
import edu.upc.sistemas.mermacero.repositorio.ProveedorRepositorio;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProveedorServicio {

    private final ProveedorRepositorio proveedorRepositorio;

    public ProveedorServicio(ProveedorRepositorio proveedorRepositorio) {
        this.proveedorRepositorio = proveedorRepositorio;
    }

    @Transactional
    public Proveedor registrar(String ruc, String razonSocial, String telefono, String email) {
        if (proveedorRepositorio.existsByRuc(ruc)) {
            throw new RecursoDuplicadoException("Ya existe un proveedor con el RUC " + ruc + ".");
        }
        Proveedor proveedor = new Proveedor(ruc, razonSocial);
        proveedor.setTelefono(telefono);
        proveedor.setEmail(email);
        return proveedorRepositorio.save(proveedor);
    }

    @Transactional(readOnly = true)
    public List<Proveedor> listar() {
        return proveedorRepositorio.findAll(Sort.by("razonSocial"));
    }
}
