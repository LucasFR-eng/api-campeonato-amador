package br.edu.satc.varzea.repository;

import br.edu.satc.varzea.entity.Time;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TimeRepository extends JpaRepository<Time, Long>, JpaSpecificationExecutor<Time> {

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    /** Filtro opcional: nome contém o texto (sem diferenciar maiúsculas). */
    static Specification<Time> nomeContem(String nome) {
        return (root, query, cb) -> nome == null || nome.isBlank() ? null
                : cb.like(cb.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }

    /** Filtro opcional: cidade contém o texto (sem diferenciar maiúsculas). */
    static Specification<Time> cidadeContem(String cidade) {
        return (root, query, cb) -> cidade == null || cidade.isBlank() ? null
                : cb.like(cb.lower(root.get("cidade")), "%" + cidade.toLowerCase() + "%");
    }
}
