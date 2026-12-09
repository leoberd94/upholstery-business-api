package com.fechup.interfaces;

import com.fechup.modelos.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /**
     * Busca un cliente por email
     */
    Optional<Customer> findByEmailCustomer(String emailCustomer);

    /**
     * Obtiene todos los clientes activos
     */
    List<Customer> findByActiveTrue();

    /**
     * Busca clientes por nombre o email (case insensitive)
     */
    List<Customer> findByNameCustomerContainingIgnoreCaseOrEmailCustomerContainingIgnoreCase(String nameCustomer, String emailCustomer);

    /**
     * Verifica si existe un cliente con el email dado
     */
    boolean existsByEmailCustomer(String emailCustomer);

    /**
     * Busca clientes por nombre de compañía
     */
    List<Customer> findByCompanyNameContainingIgnoreCase(String companyName);
}

