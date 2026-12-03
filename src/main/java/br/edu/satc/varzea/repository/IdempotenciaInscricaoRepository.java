package br.edu.satc.varzea.repository;

import br.edu.satc.varzea.entity.IdempotenciaInscricao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface IdempotenciaInscricaoRepository extends JpaRepository<IdempotenciaInscricao, Long> {

    /** A chave é isolada por time (unique {@code chave, time_id}). */
    Optional<IdempotenciaInscricao> findByChaveAndTimeId(String chave, Long timeId);

    /** Apaga as chaves vencidas; depois disso, a mesma chave volta a valer como nova. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from IdempotenciaInscricao i where i.expiraEm <= :agora")
    int removerExpiradas(@Param("agora") LocalDateTime agora);
}
