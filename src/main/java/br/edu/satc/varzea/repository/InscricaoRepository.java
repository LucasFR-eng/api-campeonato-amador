package br.edu.satc.varzea.repository;

import br.edu.satc.varzea.entity.Inscricao;
import br.edu.satc.varzea.entity.StatusInscricao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long>, JpaSpecificationExecutor<Inscricao> {

    boolean existsByCampeonatoIdAndTimeId(Long campeonatoId, Long timeId);

    boolean existsByCampeonatoIdAndTimeIdAndIdNot(Long campeonatoId, Long timeId, Long id);

    boolean existsByCampeonatoId(Long campeonatoId);

    long countByCampeonatoIdAndStatusNot(Long campeonatoId, StatusInscricao status);

    @Override
    @EntityGraph(attributePaths = {"campeonato", "time"})
    Page<Inscricao> findAll(Specification<Inscricao> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"campeonato", "time"})
    Optional<Inscricao> findById(Long id);

    static Specification<Inscricao> doCampeonato(Long campeonatoId) {
        return (root, query, cb) -> campeonatoId == null ? null
                : cb.equal(root.get("campeonato").get("id"), campeonatoId);
    }

    static Specification<Inscricao> comStatus(StatusInscricao status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }
}