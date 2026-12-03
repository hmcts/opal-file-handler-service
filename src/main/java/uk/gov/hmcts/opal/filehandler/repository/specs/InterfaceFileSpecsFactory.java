package uk.gov.hmcts.opal.filehandler.repository.specs;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity_;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.filehandler.service.request.SearchInterfaceFilesDto;

@Component
public class InterfaceFileSpecsFactory {

    public Specification<InterfaceFileEntity> createSearchSpecs(SearchInterfaceFilesDto searchDto,
        Set<Domain> userPermittedDomains) {
        List<Specification<InterfaceFileEntity>> specs = new ArrayList<>();
        if (searchDto.getSource() != null) {
            specs.add(equalsSource(searchDto.getSource()));
        }
        if (searchDto.getTarget() != null) {
            specs.add(equalsTarget(searchDto.getTarget()));
        }
        if (searchDto.getNotTarget() != null) {
            specs.add(notEqualsTarget(searchDto.getNotTarget()));
        }
        if (searchDto.getTypes() != null && !searchDto.getTypes().isEmpty()) {
            specs.add(hasTypeIn(searchDto.getTypes()));
        }
        if (searchDto.getDomain() != null) {
            specs.add(equalsOpalDomain(searchDto.getDomain()));
        }
        if (searchDto.getStatus() != null) {
            specs.add(equalsStatus(searchDto.getStatus()));
        }
        if (searchDto.getNotStatuses() != null && !searchDto.getNotStatuses().isEmpty()) {
            specs.add(hasStatusNotIn(searchDto.getNotStatuses()));
        }
        if (searchDto.getBusinessUnitId() != null) {
            specs.add(hasBusinessUnitId(searchDto.getBusinessUnitId()));
        }
        if (searchDto.getFromDate() != null) {
            specs.add(fromDate(searchDto.getFromDate()));
        }
        if (searchDto.getToDate() != null) {
            specs.add(toDate(searchDto.getToDate()));
        }
        if (userPermittedDomains != null && !userPermittedDomains.isEmpty()) {
            specs.add((root, query, builder) -> {
                var domain = root.get(InterfaceFileEntity_.opalDomain);
                return builder.or(domain.in(userPermittedDomains), builder.isNull(domain));
            });
        }
        if (searchDto.getInterfaceFileViewable() != null) {
            specs.add(isViewableInterfaceFile(searchDto.getInterfaceFileViewable()));
        }

        return Specification.allOf(specs);
    }

    public static Specification<InterfaceFileEntity> sourceFilesWithJsonFailuresWithinRetryLimit(
        Interface source,
        int maxSuperseded
    ) {
        return (sourceFile, query, builder) -> {
            Subquery<Long> failedExists = query.subquery(Long.class);
            Root<InterfaceFileEntity> failed = failedExists.from(InterfaceFileEntity.class);

            Subquery<Long> supersededCount = failedExists.subquery(Long.class);
            Root<InterfaceFileEntity> superseded = supersededCount.from(InterfaceFileEntity.class);

            supersededCount.select(builder.count(superseded));
            supersededCount.where(
                builder.equal(superseded.get(InterfaceFileEntity_.relatedInterfaceFile), sourceFile),
                builder.equal(superseded.get(InterfaceFileEntity_.type), Type.SOURCE_JSON),
                builder.equal(superseded.get(InterfaceFileEntity_.status), Status.FAILED_SUPERSEDED),
                builder.equal(superseded.get(InterfaceFileEntity_.fileName),
                    failed.get(InterfaceFileEntity_.fileName)),
                builder.equal(superseded.get(InterfaceFileEntity_.checksum),
                    failed.get(InterfaceFileEntity_.checksum)));

            failedExists.select(failed.get(InterfaceFileEntity_.interfaceFileId));
            failedExists.where(
                builder.equal(failed.get(InterfaceFileEntity_.relatedInterfaceFile), sourceFile),
                builder.equal(failed.get(InterfaceFileEntity_.source), source),
                builder.equal(failed.get(InterfaceFileEntity_.type), Type.SOURCE_JSON),
                builder.equal(failed.get(InterfaceFileEntity_.status), Status.FAILED),
                builder.lessThanOrEqualTo(supersededCount, (long) maxSuperseded));

            return builder.and(
                builder.equal(sourceFile.get(InterfaceFileEntity_.type), Type.SOURCE),
                builder.exists(failedExists));
        };
    }

    private static Specification<InterfaceFileEntity> equalsSource(Interface source) {
        return (root, query, builder)
            -> builder.equal(root.get(InterfaceFileEntity_.source), source);
    }

    private static Specification<InterfaceFileEntity> equalsTarget(Interface target) {
        return (root, query, builder)
            -> builder.equal(root.get(InterfaceFileEntity_.target), target);
    }

    private static Specification<InterfaceFileEntity> notEqualsTarget(Interface target) {
        return (root, query, builder)
            -> builder.notEqual(root.get(InterfaceFileEntity_.target), target);
    }

    private static Specification<InterfaceFileEntity> hasTypeIn(Set<Type> types) {
        return (root, query, builder)
            -> root.get(InterfaceFileEntity_.type).in(types);
    }

    private static Specification<InterfaceFileEntity> equalsOpalDomain(Domain domain) {
        return (root, query, builder)
            -> builder.equal(root.get(InterfaceFileEntity_.opalDomain), domain);
    }

    private static Specification<InterfaceFileEntity> equalsStatus(Status status) {
        return (root, query, builder)
            -> builder.equal(root.get(InterfaceFileEntity_.status), status);
    }

    private static Specification<InterfaceFileEntity> fromDate(LocalDateTime fromDate) {
        return (root, query, builder)
            -> builder.greaterThanOrEqualTo(root.get(InterfaceFileEntity_.createdDatetime), fromDate);
    }

    private static Specification<InterfaceFileEntity> toDate(LocalDateTime toDate) {
        return (root, query, builder)
            -> builder.lessThanOrEqualTo(root.get(InterfaceFileEntity_.createdDatetime), toDate);
    }

    private static Specification<InterfaceFileEntity> hasStatusNotIn(Set<Status> statuses) {
        return (root, query, builder)
            -> root.get(InterfaceFileEntity_.STATUS)
                .in(statuses)
                .not();
    }

    private static Specification<InterfaceFileEntity> hasBusinessUnitId(short businessUnitId) {
        return (root, query, builder) -> {
            // Note - the postgres array_position function actually returns null when the item does not exist,
            // but hibernate is wrapping the call in a "coalesce" and returning 0 instead, which works because
            // postgres arrays are not zero indexed.
            //
            // (I also tried using isMember() instead of native SQL function, but hibernate seemed to be recognising
            // the field as a string instead of a string array so it did not work.)
            Expression<Collection<String>> pathExp = root.get(InterfaceFileEntity_.BUSINESS_UNIT_ID);
            Expression<Short> valueExp = builder.literal(businessUnitId);
            Expression<Integer> funcExp = builder.function("array_position", Integer.class, pathExp, valueExp);
            return builder.notEqual(funcExp, 0);
        };
    }

    private static Specification<InterfaceFileEntity> isViewableInterfaceFile(boolean viewableInterfaceFile) {
        List<Interface> sources = Arrays.stream(Interface.values())
            .filter(source -> source.isInterfaceFileViewable() == viewableInterfaceFile)
            .toList();

        Set<Status> statuses = Set.of(Status.FAILED_SUPERSEDED, Status.DUPLICATE, Status.SUPERSEDED);

        return (root, query, builder) -> {
            var source = root.get(InterfaceFileEntity_.source).in(sources);
            var status = root.get(InterfaceFileEntity_.status).in(statuses);

            return viewableInterfaceFile
                ? builder.and(source, status.not(), root.get(InterfaceFileEntity_.type).notEqualTo(Type.SOURCE_JSON))
                : builder.or(source, status);
        };
    }
}
