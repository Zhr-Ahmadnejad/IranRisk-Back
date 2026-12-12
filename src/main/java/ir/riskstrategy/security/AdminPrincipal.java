package ir.riskstrategy.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class AdminPrincipal implements UserDetails {

    private final UUID id;
    private final String username;
    private final List<String> roles;
    private final Collection<? extends GrantedAuthority> authorities;

    public AdminPrincipal(UUID id, String username, List<String> roles) {
        this.id = id;
        this.username = username;
        this.roles = List.copyOf(roles);
        this.authorities = roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }

    public UUID getId() {
        return id;
    }

    public List<String> getRoles() {
        return roles;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return username;
    }
}
