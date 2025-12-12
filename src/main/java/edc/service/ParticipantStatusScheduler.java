package edc.service;

import edc.entity.Participant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParticipantStatusScheduler
        extends AbstractStatusScheduler<Participant, Participant.CurrentOperation> {

    private final ParticipantService participantService;
    private final EdcClient edcClient;

    @Override
    protected List<Participant> getPendingEntities() {
        return participantService.getAllParticipants(
                List.of(Participant.CurrentOperation.PROVISION_IN_PROGRESS,
                        Participant.CurrentOperation.DEPROVISION_IN_PROGRESS));
    }

    @Override
    protected Participant.CurrentOperation fetchStatusFromEdc(Participant entity) {
        // var par = edcClient.getParticipantByDid(entity.getName(),
        //      Base64.getEncoder().encodeToString(entity.getDid().getBytes()));
        var par = edcClient.getParticipantByDid(entity.getName(), "c3VwZXItdXNlcg==");
        return par != null ? switch (par.getState()) {
            case ACTIVE -> Participant.CurrentOperation.ACTIVE;
            case NOT_ACTIVE -> Participant.CurrentOperation.DEPROVISION_COMPLETED;
            default -> Participant.CurrentOperation.PROVISION_FAILED;
        } : null;
    }

    @Override
    protected Mono<Void> updateStatusReactive(Participant entity, Participant.CurrentOperation statusFromEdc) {
        if (statusFromEdc != null && entity.getCurrentOperation() != statusFromEdc) {
            return Mono.fromRunnable(() -> participantService.setParticipantStatus(entity.getExternalId(), statusFromEdc))
                    .subscribeOn(Schedulers.boundedElastic())
                    .doOnSuccess(v -> log.info("Updated participant {} to {}", entity.getExternalId(), statusFromEdc)).then();
        }
        return Mono.empty();
    }


    @Override
    protected Mono<Void> updateStatusErrorReactive(Participant entity, Throwable ex) {
        return Mono.fromRunnable(() -> participantService.setParticipantStatus(entity.getExternalId(), Participant.CurrentOperation.ERROR))
                .subscribeOn(Schedulers.boundedElastic())
                .doOnSuccess(v -> log.warn("Updated participant {} to ERROR: {}", entity.getExternalId(), ex.getMessage())).then();
    }

}
