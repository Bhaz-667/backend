package com.kalos.backend.security.admin;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

/** Authentification établie : le principal est un AdminPrincipal (injectable via @AuthenticationPrincipal). */
public class AdminAuthenticationToken extends AbstractAuthenticationToken {

    private final AdminPrincipal principal;

    public AdminAuthenticationToken(AdminPrincipal principal, Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.principal = principal;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return null;
    }

    @Override
    public AdminPrincipal getPrincipal() {
        return principal;
    }
}