package com.kalos.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Un RestClient dédié par fournisseur externe : chaque bean correspond à un seul partenaire,
 * avec ses propres en-têtes par défaut et ses propres timeouts.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient coinPaymentsRestClient(CoinPaymentsProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(buildRequestFactory())
                .build();
    }

    @Bean
    public RestClient payDunyaRestClient(PayDunyaProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .defaultHeader("PAYDUNYA-MASTER-KEY", properties.getMasterKey())
                .defaultHeader("PAYDUNYA-PRIVATE-KEY", properties.getPrivateKey())
                .defaultHeader("PAYDUNYA-TOKEN", properties.getToken())
                .requestFactory(buildRequestFactory())
                .build();
    }

    /** RestClient dédié pour l'API de collecte PayDunya (v1)[cite: 20]. */
    @Bean
    public RestClient payDunyaCollectRestClient(PayDunyaProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.getCollectBaseUrl())
                .defaultHeader("PAYDUNYA-MASTER-KEY", properties.getMasterKey())
                .defaultHeader("PAYDUNYA-PRIVATE-KEY", properties.getPrivateKey())
                .defaultHeader("PAYDUNYA-TOKEN", properties.getToken())
                .requestFactory(buildRequestFactory())
                .build();
    }

    /** Frankfurter est public et sans authentification : aucun en-tête secret à configurer. */
    @Bean
    public RestClient frankfurterRestClient(FrankfurterProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(buildRequestFactory())
                .build();
    }

    private ClientHttpRequestFactory buildRequestFactory() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .build()
        );
        factory.setReadTimeout(Duration.ofSeconds(15));
        return factory;
    }
}