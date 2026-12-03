package br.edu.satc.varzea.repository;

import br.edu.satc.varzea.entity.Partida;
import br.edu.satc.varzea.entity.StatusPartida;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartidaRepository extends JpaRepository<Partida, Long>, JpaSpecificationExecutor<Partida> {

    /** Time aparece em alguma partida, como mandante ou visitante (regra 6 do README). */
    boolean existsByMandanteIdOrVisitanteId(Long mandanteId, Long visitanteId);

    /** Campeonato tem alguma partida registrada (usado para bloquear a exclusão do campeonato). */
    boolean existsByCampeonatoId(Long campeonatoId);

    /** Time jogou (como mandante ou visitante) neste campeonato; usado para bloquear a exclusão da inscrição. */
    @Query("""
            select count(p) > 0 from Partida p
            where p.campeonato.id = :campeonatoId
              and (p.mandante.id = :timeId or p.visitante.id = :timeId)
            """)
    boolean timeJogouNoCampeonato(@Param("campeonatoId") Long campeonatoId, @Param("timeId") Long timeId);

    /** Carrega campeonato e times junto na listagem, para não fazer uma consulta por partida. */
    @Override
    @EntityGraph(attributePaths = {"campeonato", "mandante", "visitante"})
    Page<Partida> findAll(Specification<Partida> spec, Pageable pageable);

    static Specification<Partida> doCampeonato(Long campeonatoId) {
        return (root, query, cb) -> campeonatoId == null ? null
                : cb.equal(root.get("campeonato").get("id"), campeonatoId);
    }

    static Specification<Partida> naRodada(Integer rodada) {
        return (root, query, cb) -> rodada == null ? null : cb.equal(root.get("rodada"), rodada);
    }

    static Specification<Partida> comStatus(StatusPartida status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }
}
