package edc.repository;

import edc.entity.Credential;
import edc.entity.Participant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CredentialRepository extends JpaRepository<Credential, Long> {

    Optional<Credential> findByExternalId(String externalId);

    List<Credential> findByStatus(Credential.CredentialStatus status);

    @Query("SELECT c FROM Credential c WHERE c.participant = :participant AND " +
           "(:status IS NULL OR c.status = :status)")
    List<Credential> findByParticipantAndStatus(@Param("participant") Participant participant,
                                               @Param("status") Credential.CredentialStatus status);

}
