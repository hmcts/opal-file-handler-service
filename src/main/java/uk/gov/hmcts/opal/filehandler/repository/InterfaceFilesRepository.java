package uk.gov.hmcts.opal.filehandler.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;

@Repository
public interface InterfaceFilesRepository extends JpaRepository<InterfaceFileEntity, Long>,
    JpaSpecificationExecutor<InterfaceFileEntity> {

    List<InterfaceFileEntity> findByTypeAndChecksumAndFileName(Type type, String checksum, String fileName);

    Optional<InterfaceFileEntity> findByFileNameAndChecksumAndStatus(String fileName, String checksum, Status status);

    Optional<InterfaceFileEntity> findByTypeAndFileNameAndChecksumAndStatusIn(Type type, String fileName,
        String checksum, List<Status> status);

    Optional<InterfaceFileEntity> findByTypeAndFileNameAndStatusIn(Type type, String fileName, List<Status> status);

    List<InterfaceFileEntity> findAllByFileNameAndChecksumAndStatus(
        String fileName,
        String checksum,
        Status status);


    Optional<InterfaceFileEntity> findByRelatedInterfaceFileInterfaceFileIdAndTypeAndFileNameAndChecksumAndStatusIn(
        Long relatedInterfaceFileId,
        Type type,
        String fileName,
        String checksum,
        List<Status> status);

    Optional<InterfaceFileEntity> findByRelatedInterfaceFileInterfaceFileIdAndTypeAndFileNameAndStatusIn(
        Long relatedInterfaceFileId,
        Type type,
        String fileName,
        List<Status> status);

    List<InterfaceFileEntity> findAllByRelatedInterfaceFileInterfaceFileIdAndTypeAndFileNameAndChecksumAndStatus(
        Long relatedInterfaceFileId,
        Type type,
        String fileName,
        String checksum,
        Status status);

    boolean existsByFilestoreUuidAndSourceAndInterfaceFileIdNot(UUID filestoreUuid, Interface source,
        long interfaceFileId);

    boolean existsByOpalDomainAndDomainInterfaceJobId(Domain domain, Long interfaceJobId);

    // TODO should we be filtering by target or source ?
    Optional<InterfaceFileEntity> findFirstByTargetOrderByCreatedDatetimeDesc(Interface target);

}
