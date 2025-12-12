package edc.service;

import edc.dto.CredentialResponse;
import edc.dto.ParticipantResponse;
import edc.exception.ParticipantServiceException;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service
public class EdcClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${edc.api.key}")
    private String apiKey;

    //@Value("${edc.api.base-url}")
    // String edcHost; // e.g. "edc-organizationA.io"

    public EdcClient(WebClient.Builder webClientBuilder) {
        this.webClientBuilder = webClientBuilder;
    }

    private WebClient buildClient(String edcHost) {
        return webClientBuilder
                .baseUrl(edcHost)
                .defaultHeader("Accept", "application/json")
                .defaultHeader("X-Api-Key", apiKey)
                .build();
    }

    /**
     * Retrieves all participants of a specific dataspace.
     */
    public List<ParticipantResponse> getAllParticipants(String dataspaceId) {
        try {
            ParticipantResponse[] participants = buildClient("http://identityhub." + dataspaceId + ".svc.cluster.local:7081")
                    .get()
                    .uri("/api/identity/v1alpha/participants", dataspaceId)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, this::mapError)
                    .bodyToMono(ParticipantResponse[].class)
                    .retryWhen(retrySpec("getAllParticipants"))
                    .block();

            if (participants == null) return List.of();
            log.info("Retrieved {} participants from dataspace {}", participants.length, dataspaceId);
            return List.of(participants);

        } catch (Exception e) {
            log.error("Error while retrieving participants from dataspace {}: {}", dataspaceId, e.getMessage(), e);
            throw new ParticipantServiceException("Error retrieving participants", e);
        }
    }

    public ParticipantResponse getParticipantByDid(@NotBlank(message = "Dataspace ID is required") String dataspaceId,
                                                   @NotBlank(message = "External ID is required") String did) {
        try {
            return buildClient("http://identityhub." + dataspaceId + ".svc.cluster.local:7081")
                    .get()
                    .uri("/api/identity/v1alpha/participants/{id}", did)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, this::mapError)
                    .bodyToMono(ParticipantResponse.class)
                    .retryWhen(retrySpec("getParticipantByDid"))
                    .block();

        } catch (WebClientResponseException e) {
            throw new ParticipantServiceException(
                    "HTTP error calling EDC: " + e.getStatusCode() + " - " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            throw new ParticipantServiceException("Generic error calling EDC", e);
        }
    }

    public CredentialResponse getCredentialByID(
            @NotBlank(message = "Dataspace ID is required") String dataspaceId,
            @NotBlank(message = "External ID is required") String externalId) {
        try {
            return buildClient("http://identityhub." + dataspaceId + ".svc.cluster.local:7081")
                    .get()
                    .uri("/api/identity/v1alpha/participants/super-user/credentials/{id}", externalId)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, this::mapError)
                    .bodyToMono(CredentialResponse.class)
                    .retryWhen(retrySpec("getCredentialByID"))
                    .block();

        } catch (Exception e) {
            log.error("Error while retrieving credential {}: {}", externalId, e.getMessage(), e);
            throw new ParticipantServiceException("Error retrieving credential " + externalId, e);
        }
    }

    /**
     * Maps HTTP errors to custom exceptions.
     */
    private Mono<Throwable> mapError(org.springframework.web.reactive.function.client.ClientResponse clientResponse) {
        return clientResponse.bodyToMono(String.class)
                .defaultIfEmpty("No error message")
                .flatMap(body -> {
                    if (clientResponse.statusCode().is4xxClientError()) {
                        return Mono.error(new ParticipantServiceException(
                                "EDC client error: " + clientResponse.statusCode() + " - " + body));
                    }
                    return Mono.error(new ParticipantServiceException(
                            "EDC server error: " + clientResponse.statusCode() + " - " + body));
                });
    }

    /**
     * Retry only for transient errors (5xx or network).
     */
    private Retry retrySpec(String operation) {
        return Retry.backoff(3, Duration.ofSeconds(2)) // max 3 retries, exponential backoff
                .filter(ex -> !(ex instanceof ParticipantServiceException)) // do NOT retry 4xx errors
                .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) ->
                        new ParticipantServiceException("Retries exhausted for " + operation, retrySignal.failure()))
                .doBeforeRetry(retrySignal -> log.warn(
                        "Retry {}/3 for operation {}: {}",
                        retrySignal.totalRetries() + 1,
                        operation,
                        retrySignal.failure().getMessage()
                ));
    }
}