package edc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParticipantResponse {

    private String participantContextId;

    private Long createdDate;

    private Long lastModifiedDate;

    private State state;

    private String apiTokenAlias;

    private String did;

    private List<String> roles;

    private Map<String, Object> properties;

    @Getter
    public enum State {
        UNKNOWN(0),
        ACTIVE(1),
        NOT_ACTIVE(2);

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
