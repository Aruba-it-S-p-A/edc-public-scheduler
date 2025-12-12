package edc.service;

import edc.exception.ParticipantServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;

@Slf4j
public abstract class AbstractStatusScheduler<T, S> {

    /**
     * Maximum number of entities to process in parallel.
     */
    protected int maxConcurrency = 10;

    /**
     * Returns the pending entities to be checked.
     */
    protected abstract List<T> getPendingEntities();

    /**
     * Calls EDC to fetch the updated status.
     */
    protected abstract S fetchStatusFromEdc(T entity);

    /**
     * Updates the local status in the DB reactively.
     */
    protected abstract Mono<Void> updateStatusReactive(T entity, S statusFromEdc);

    /**
     * Marks the entity as irrecoverable error reactively.
     */
    protected abstract Mono<Void> updateStatusErrorReactive(T entity, Throwable ex);

    /**
     * Executes periodic polling.
     */
    @Scheduled(fixedDelayString = "${edc.scheduler.polling.delay:30000}")
    public void pollEntities() {
        List<T> pending = getPendingEntities();
        if (pending.isEmpty()) {
            log.trace("No entities to verify");
            return;
        }
        log.info("Found {} entities to verify", pending.size());

        Flux.fromIterable(pending)
                .parallel(maxConcurrency)                     // parallelize up to maxConcurrency
                .runOn(Schedulers.boundedElastic())           // run on boundedElastic
                .flatMap(entity ->
                        Mono.fromCallable(() -> fetchStatusFromEdc(entity))
                                .retryWhen(retrySpec(entity))
                                .flatMap(status -> {
                                    if (status != null) {
                                        return updateStatusReactive(entity, status);
                                    } else {
                                        log.warn("Null status for entity {}", entity);
                                        return Mono.empty();
                                    }
                                })
                                .onErrorResume(ex -> {
                                    log.error("Irreversible error on entity {}: {}", entity, ex.getMessage(), ex);
                                    return updateStatusErrorReactive(entity, ex);
                                })
                )
                .sequential()  // recombine results to allow blockLast()
                .blockLast();
    }

    /**
     * Retry only for transient errors (network, 5xx).
     */
    private Retry retrySpec(T entity) {
        return Retry.backoff(3, Duration.ofSeconds(2))
                .filter(ex -> !(ex instanceof ParticipantServiceException))
                .doBeforeRetry(signal -> log.warn(
                        "Retry {}/3 for fetchStatusFromEdc on entity {}: {}",
                        signal.totalRetries() + 1, entity, signal.failure().getMessage()
                ))
                .onRetryExhaustedThrow((spec, signal) ->
                        new ParticipantServiceException(
                                "Retries exhausted for fetchStatusFromEdc on entity " + entity,
                                signal.failure()
                        )
                );
    }
}