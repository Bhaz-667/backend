package com.kalos.backend.exception;

/**
 * Le fournisseur a répondu sans ambiguïté qu'AUCUN retrait n'a été créé. À ne pas confondre avec
 * ExternalProviderException (timeout, réponse illisible), qui est ambiguë : le retrait a peut-être été créé.
 * Interne : ne remonte jamais jusqu'à une réponse HTTP publique.
 */
public class CryptoWithdrawalRejectedException extends RuntimeException {

    public CryptoWithdrawalRejectedException(String providerMessage) {
        super(providerMessage);
    }
}