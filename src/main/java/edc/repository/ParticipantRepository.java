package edc.repository;

import edc.entity.Participant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ParticipantRepository extends JpaRepository<Participant, Long> {

    Optional<Participant> findByExternalId(String externalId);

    List<Participant> findByCurrentOperationIn(Collection<Participant.CurrentOperation> currentOperations);
}
