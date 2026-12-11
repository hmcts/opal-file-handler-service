package uk.gov.hmcts.opal.filehandler.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.gov.hmcts.opal.filehandler.entity.VpfpoRegistrationEntity;

@Repository
public interface VpfpoRegistrationsRepository extends JpaRepository<VpfpoRegistrationEntity, Long> {

    @EntityGraph(attributePaths = "interfaceFile")
    List<VpfpoRegistrationEntity> findAllByAcknowledgedFalse();

    Optional<VpfpoRegistrationEntity> findByVpfpoRegistrationId(long vpfpoRegistrationId);
}
