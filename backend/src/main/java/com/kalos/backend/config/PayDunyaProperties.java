package com.kalos.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "kalos.paydunya")
@Getter
@Setter
public class PayDunyaProperties {

    private String baseUrl;
    private String masterKey;
    private String privateKey;
    private String publicKey;
    private String token;

    /** URL publique de notre endpoint de callback, communiquée à PayDunya lors du déclenchement du versement. */
    private String callbackUrl;

    /** Base de l'API de collecte (v1). Distincte de baseUrl (déboursement, v2)[cite: 20]. */
    private String collectBaseUrl;

    /** URL publique de notre callback de collecte (corps form-urlencoded)[cite: 20]. */
    private String collectCallbackUrl;

    private String storeName;

    /** SoftPay exige un nom, un e-mail et une adresse alors que KALOS est sans compte : valeurs génériques configurables[cite: 20]. */
    private String collectCustomerName;
    private String collectCustomerEmail;
    private String collectCustomerAddress;
}