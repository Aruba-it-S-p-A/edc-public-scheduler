package edc.dto;

import lombok.Data;
import lombok.Getter;

@Data
public class CredentialResponse {
    private String participantContextId;
    private String id;
    private long timestamp;
    private String issuerId;
    private String holderId;
    private Metadata metadata;
    private State state; // numeric code (100, 200, 300, 400, 500, 600)
    private Long timeOfLastStatusUpdate;
    private Object issuancePolicy;
    private Object reissuancePolicy;
    private VerifiableCredential verifiableCredential;

    @Data
    public static class Metadata {
        private String credentialObjectId;
    }

    @Data
    public static class VerifiableCredential {
        private String rawVc;
        private String format;
        private Object credential;
    }

    @Getter
    public enum State {
        EXPIRED(400),
        ISSUED(500),
        REVOKED(800);

        // TODO To be completed

        private final int code;

        State(int code) {
            this.code = code;
        }

        public static State fromCode(int code) {
            for (State state : State.values()) {
                if (state.getCode() == code) {
                    return state;
                }
            }
            throw new IllegalArgumentException("Unknown state code: " + code);
        }
    }
}
