package ir.riskstrategy.appdistribution;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AndroidReleaseRepository extends JpaRepository<AndroidRelease, UUID> {

    Optional<AndroidRelease> findByCurrentReleaseTrue();
}
