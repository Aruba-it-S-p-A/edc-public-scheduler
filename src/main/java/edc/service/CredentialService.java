package edc.service;

import edc.entity.Credential;
import edc.entity.Participant;
import edc.exception.ParticipantServiceException;
import edc.repository.CredentialRepository;
import edc.repository.ParticipantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CredentialService {

    /**
     *
     */
    private final CredentialRepository credentialRepository;

    /**
     *
     */
    private final ParticipantRepository participantRepository;

    public List<Credential> getCredentials(Credential.CredentialStatus status) {
        return credentialRepository.findByStatus(status);
    }

    /**
     *
     * @param participantId
     * @param status
     * @return
     */
    public List<Credential> findCredentialsByParticipant(String participantId,
                                                         Credential.CredentialStatus status) {
        final Participant participant = participantRepository.findByExternalId(participantId)
                .orElseThrow(() -> new ParticipantServiceException("Participant not found with external ID: " + participantId));
        return credentialRepository.findByParticipantAndStatus(participant, status);
    }

    /**
     *
     * @param participantId
     * @param credentialId
     * @return
     */
    public Credential findCredentialByExternalId(String participantId, String credentialId) {
        final Participant participant = participantRepository.findByExternalId(participantId)
                .orElseThrow(() -> new ParticipantServiceException("Participant not found with external ID: " + participantId));
        final Credential credential = credentialRepository.findByExternalId(credentialId)
                .orElseThrow(() -> new ParticipantServiceException("Credential not found with external ID: " + credentialId));
        if (!credential.getParticipant().equals(participant)) {
            throw new ParticipantServiceException("Credential does not belong to the specified participant");
        }
        return credential;
    }

    /**
     *
     * @param credentialId
     * @param status
     * @return
     */
    public Credential setCredentialStatus(String credentialId, Credential.CredentialStatus status) {
        final Credential credential = credentialRepository.findByExternalId(credentialId)
                .orElseThrow(() -> new ParticipantServiceException("Credential not found with external ID: " + credentialId));
        credential.setStatus(status);
        if (status == Credential.CredentialStatus.ISSUED) {
            credential.setIssuedAt(OffsetDateTime.now());
        }
        Credential updatedCredential = credentialRepository.save(credential);
        log.info("Updated credential status to {} for credential ID: {}", status, credentialId);
        return updatedCredential;
    }

    /**
     *
     * @param credentialId
     * @param credentialHash
     * @param expiresAt
     * @return
     */
    public Credential updateCredentialDetails(String credentialId, String credentialHash, OffsetDateTime expiresAt) {
        final Credential credential = credentialRepository.findByExternalId(credentialId)
                .orElseThrow(() -> new ParticipantServiceException("Credential not found with external ID: " + credentialId));
        credential.setCredentialHash(credentialHash);
        credential.setExpiresAt(expiresAt);
        credential.setStatus(Credential.CredentialStatus.ISSUED);
        credential.setIssuedAt(OffsetDateTime.now());
        final Credential updatedCredential = credentialRepository.save(credential);
        log.info("Updated credential details for credential ID: {}", credentialId);
        return updatedCredential;
    }

}
