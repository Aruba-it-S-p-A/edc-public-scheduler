package edc.service;

import edc.entity.Participant;
import edc.exception.ParticipantServiceException;
import edc.repository.ParticipantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ParticipantService {

    /**
     *
     */
    private final ParticipantRepository participantRepository;

    /**
     *
     * @param status
     * @return
     */
    public List<Participant> getAllParticipants(final List<Participant.CurrentOperation> status) {
        return participantRepository.findByCurrentOperationIn(status);
    }

    /**
     *
     * @param externalId
     * @return
     */
    public Participant getParticipantByExternalId(final String externalId) {
        return participantRepository.findByExternalId(externalId)
                .orElseThrow(() -> new ParticipantServiceException("Participant not found with external ID: " + externalId));
    }

    /**
     *
     * @param externalId
     * @param status
     */
    public void setParticipantStatus(final String externalId, final Participant.CurrentOperation status) {
        final Participant participant = participantRepository.findByExternalId(externalId)
                .orElseThrow(() -> new ParticipantServiceException("Participant not found with external ID: " + externalId));
        participant.setCurrentOperation(status);
        final Participant updatedParticipant = participantRepository.save(participant);
        log.info("Updated participant status to {} for external_id: {}", updatedParticipant.getCurrentOperation(), updatedParticipant.getExternalId());
    }

}
