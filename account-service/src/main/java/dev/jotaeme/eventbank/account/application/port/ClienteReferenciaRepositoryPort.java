package dev.jotaeme.eventbank.account.application.port;

import dev.jotaeme.eventbank.account.domain.model.ClienteReferencia;

import java.util.Optional;

public interface ClienteReferenciaRepositoryPort {

    Optional<ClienteReferencia> findById(Long id);

    Optional<ClienteReferencia> findByNombre(String nombre);

    ClienteReferencia save(ClienteReferencia clienteReferencia);
}
