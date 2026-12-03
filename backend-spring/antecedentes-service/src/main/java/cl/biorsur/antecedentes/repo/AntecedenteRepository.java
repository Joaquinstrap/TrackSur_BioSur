package cl.biorsur.antecedentes.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.biorsur.antecedentes.domain.Antecedente;

public interface AntecedenteRepository extends JpaRepository<Antecedente, String> {

    Optional<Antecedente> findFirstByClientIdOrderByActualizadoEnDesc(String clientId);
}
