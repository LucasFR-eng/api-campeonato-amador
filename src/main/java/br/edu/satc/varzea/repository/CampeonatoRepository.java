package br.edu.satc.varzea.repository;

import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Modalidade;
import br.edu.satc.varzea.entity.StatusCampeonato;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CampeonatoRepository extends JpaRepository<Campeonato, Long>, JpaSpecificationExecutor<Campeonato> {

    boolean existsByNomeIgnoreCaseAndTemporada(String nome, Integer temporada);

    boolean existsByNomeIgnoreCaseAndTemporadaAndIdNot(String nome, Integer temporada, Long id);

    /** Filtro opcional: nome contém o texto (sem diferenciar maiúsculas). */
    static Specification<Campeonato> nomeContem(String nome) {
        return (root, query, cb) -> nome == null || nome.isBlank() ? null
                : cb.like(cb.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }

    static Specification<Campeonato> daModalidade(Modalidade modalidade) {
        return (root, query, cb) -> modalidade == null ? null : cb.equal(root.get("modalidade"), modalidade);
    }

    static Specification<Campeonato> comStatus(StatusCampeonato status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    static Specification<Campeonato> daTemporada(Integer temporada) {
        return (root, query, cb) -> temporada == null ? null : cb.equal(root.get("temporada"), temporada);
    }
}
