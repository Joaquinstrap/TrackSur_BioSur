package cl.biorsur.registro.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.biorsur.registro.domain.Operador;

public interface OperadorRepository extends JpaRepository<Operador, String> {

    Optional<Operador> findByRun(String run);

    boolean existsByRun(String run);
}
