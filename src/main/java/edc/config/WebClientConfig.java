package edc.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Configuration
public class WebClientConfig {

    @Value("${edc.api.client.base-timeout:5000}")
    private int baseTimeout;

    @Value("${edc.api.client.read-timeout:10000}")
    private int readTimeout;

    @Value("${edc.api.client.retry.max-attempts:3}")
    private int maxAttempts;

    @Value("${edc.api.client.retry.backoff-ms:2000}")
    private long backoffMs;

    @Bean
    public WebClient.Builder webClientBuilder() {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, baseTimeout)
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(readTimeout, TimeUnit.MILLISECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(readTimeout, TimeUnit.MILLISECONDS)));

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                // add logging and retry filters
                // .filter(logRequest())
                .filter((request, next) -> next.exchange(request)
                        .retryWhen(Retry.backoff(maxAttempts, Duration.ofMillis(backoffMs))
                                .filter(throwable -> !(throwable instanceof IllegalArgumentException)) // example: do not retry for logical client errors
                        )
                );
    }

    private ExchangeFilterFunction logRequest() {
        return (request, next) -> {
            return next.exchange(request);
        };
    }
}
