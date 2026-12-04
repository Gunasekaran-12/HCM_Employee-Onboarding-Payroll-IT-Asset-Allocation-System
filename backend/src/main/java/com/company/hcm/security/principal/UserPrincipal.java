package com.company.hcm.security.principal;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;

@Getter
public class UserPrincipal implements UserDetails {

    private final String id;
    private final String email;
    private final String password;
    private final String firstName;
    private final String lastName;
    private final Set<String> roles;
    private final boolean active;
    private final boolean accountLocked;
    private final Collection<? extends GrantedAuthority> authorities;

    public UserPrincipal(
            String id,
            String email,
            String password,
            String firstName,
            String lastName,
            Set<String> roles,
            boolean active,
            boolean accountLocked,
            Collection<? extends GrantedAuthority> authorities
    ) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
        this.roles = roles;
        this.active = active;
        this.accountLocked = accountLocked;
        this.authorities = authorities;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getPrimaryRole() {
        return roles.stream().findFirst().orElse("EMPLOYEE");
    }

    public boolean hasAnyRole(String... targetRoles) {
        for (String role : targetRoles) {
            if (roles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !accountLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
