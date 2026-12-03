package br.edu.satc.varzea.repository;

import br.edu.satc.varzea.entity.Inscricao;
import br.edu.satc.varzea.entity.StatusInscricao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long>, JpaSpecificationExecutor<Inscricao> {

    boolean existsByCampeonatoIdAndTimeId(Long campeonatoId, Long timeId);

    /** Regra 4: o time tem inscrição com o status pedido (ex.: CONFIRMADA) no campeonato. */
    boolean existsByCampeonatoIdAndTimeIdAndStatus(Long campeonatoId, Long timeId, StatusInscricao status);

    boolean existsByCampeonatoId(Long campeonatoId);

    boolean existsByTimeId(Long timeId);

    /** Vagas ocupadas: conta as inscrições que não foram canceladas (regra 3, limite maxTimes). */
    long countByCampeonatoIdAndStatusNot(Long campeonatoId, StatusInscricao status);

    /** Carrega campeonato e time junto na listagem, para não fazer uma consulta por inscrição. */
    @Override
    @EntityGraph(attributePaths = {"campeonato", "time"})
    Page<Inscricao> findAll(Specification<Inscricao> spec, Pageable pageable);

    static Specification<Inscricao> doCampeonato(Long campeonatoId) {
        return (root, query, cb) -> cb.equal(root.get("campeonato").get("id"), campeonatoId);
    }

    static Specification<Inscricao> comStatus(StatusInscricao status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }
}
