package edc.service;

import edc.entity.Credential;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CredentialStatusScheduler
        extends AbstractStatusScheduler<Credential, Credential.CredentialStatus> {

    private final CredentialService credentialService;
    private final EdcClient edcClient;

    @Override
    protected List<Credential> getPendingEntities() {
        return credentialService.getCredentials(Credential.CredentialStatus.REQUESTED);
    }

    @Override
    protected Credential.CredentialStatus fetchStatusFromEdc(final Credential entity) {
        // This call blocks here, so we schedule on boundedElastic in the reactive flow
        var state = edcClient.getCredentialByID(entity.getParticipant().getName(), entity.getExternalId()).getState();
        return state != null ? switch (state) {
            case ISSUED -> Credential.CredentialStatus.ISSUED;
            case REVOKED -> Credential.CredentialStatus.REVOKED;
            case EXPIRED -> Credential.CredentialStatus.EXPIRED;
        } : null;
    }

    @Override
    protected Mono<Void> updateStatusReactive(final Credential entity, final Credential.CredentialStatus statusFromEdc) {
        if (statusFromEdc != null && entity.getStatus() != statusFromEdc) {
            return Mono.fromRunnable(() -> {
                        credentialService.setCredentialStatus(entity.getExternalId(), statusFromEdc);
                        log.info("Updated credential {} to {}", entity.getExternalId(), statusFromEdc);
                    })
                    .subscribeOn(Schedulers.boundedElastic()).then(); // Move blocking work to a dedicated thread
        }
        return Mono.empty();
    }

    @Override
    protected Mono<Void> updateStatusErrorReactive(final Credential entity, Throwable ex) {
        return Mono.fromRunnable(() -> {
                    credentialService.setCredentialStatus(entity.getExternalId(), Credential.CredentialStatus.ERROR);
                    log.warn("Updated credential {} to ERROR: {}", entity.getExternalId(), ex.getMessage());
                })
                .subscribeOn(Schedulers.boundedElastic()).then(); // Same here: offload blocking work
    }
}
