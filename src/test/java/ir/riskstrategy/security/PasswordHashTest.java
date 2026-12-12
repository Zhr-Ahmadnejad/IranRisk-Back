package ir.riskstrategy.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordHashTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(12);

    @Test
    void bcryptVerifiesOnlyTheOriginalPassword() {
        String hash = passwordEncoder.encode("correct-password");

        assertThat(passwordEncoder.matches("correct-password", hash)).isTrue();
        assertThat(passwordEncoder.matches("wrong-password", hash)).isFalse();
        assertThat(hash).doesNotContain("correct-password");
    }
}
