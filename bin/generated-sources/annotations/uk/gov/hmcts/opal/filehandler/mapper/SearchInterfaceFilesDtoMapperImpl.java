package uk.gov.hmcts.opal.filehandler.mapper;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.filehandler.service.request.SearchInterfaceFilesDto;
import uk.gov.hmcts.opal.generated.model.DomainEnumTypes;
import uk.gov.hmcts.opal.generated.model.InterfaceFileEnumInterfaceFile;
import uk.gov.hmcts.opal.generated.model.InterfaceFileTypeEnumInterfaceFile;
import uk.gov.hmcts.opal.generated.model.StatusEnumInterfaceFile;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-11-23T09:42:28+0000",
    comments = "version: 1.6.3, compiler: Eclipse JDT (IDE) 3.46.200.v20261008-1115, environment: Java 25.0.4.1 (Eclipse Adoptium)"
)
@Component
public class SearchInterfaceFilesDtoMapperImpl implements SearchInterfaceFilesDtoMapper {

    @Override
    public SearchInterfaceFilesDto toSearchInterfaceFilesDto(InterfaceFileEnumInterfaceFile source, InterfaceFileEnumInterfaceFile target, InterfaceFileEnumInterfaceFile notTarget, List<InterfaceFileTypeEnumInterfaceFile> types, DomainEnumTypes domain, StatusEnumInterfaceFile status, List<StatusEnumInterfaceFile> notStatuses, Short businessUnitId, LocalDateTime fromDate, LocalDateTime toDate) {

        SearchInterfaceFilesDto.SearchInterfaceFilesDtoBuilder searchInterfaceFilesDto = SearchInterfaceFilesDto.builder();

        searchInterfaceFilesDto.source( interfaceFileEnumInterfaceFileToInterface( source ) );
        searchInterfaceFilesDto.target( interfaceFileEnumInterfaceFileToInterface( target ) );
        searchInterfaceFilesDto.notTarget( interfaceFileEnumInterfaceFileToInterface( notTarget ) );
        searchInterfaceFilesDto.types( interfaceFileTypeEnumInterfaceFileListToTypeSet( types ) );
        searchInterfaceFilesDto.domain( domainEnumTypesToDomain( domain ) );
        searchInterfaceFilesDto.status( statusEnumInterfaceFileToStatus( status ) );
        searchInterfaceFilesDto.notStatuses( statusEnumInterfaceFileListToStatusSet( notStatuses ) );
        searchInterfaceFilesDto.businessUnitId( businessUnitId );
        searchInterfaceFilesDto.fromDate( fromDate );
        searchInterfaceFilesDto.toDate( toDate );

        return searchInterfaceFilesDto.build();
    }

    protected Domain domainEnumTypesToDomain(DomainEnumTypes domainEnumTypes) {
        if ( domainEnumTypes == null ) {
            return null;
        }

        Domain domain;

        switch ( domainEnumTypes ) {
            case FINES: domain = Domain.FINES;
            break;
            case MAINTENANCE: domain = Domain.MAINTENANCE;
            break;
            case FILE_HANDLER: domain = Domain.FILE_HANDLER;
            break;
            case CONFISCATION: domain = Domain.CONFISCATION;
            break;
            default: throw new IllegalArgumentException( "Unexpected enum constant: " + domainEnumTypes );
        }

        return domain;
    }

    protected Status statusEnumInterfaceFileToStatus(StatusEnumInterfaceFile statusEnumInterfaceFile) {
        if ( statusEnumInterfaceFile == null ) {
            return null;
        }

        Status status;

        switch ( statusEnumInterfaceFile ) {
            case DUPLICATE: status = Status.DUPLICATE;
            break;
            case INGESTED: status = Status.INGESTED;
            break;
            case SUCCESS: status = Status.SUCCESS;
            break;
            case SUCCESS_NO_TRANSACTIONS: status = Status.SUCCESS_NO_TRANSACTIONS;
            break;
            case SUPERSEDED: status = Status.SUPERSEDED;
            break;
            case FAILED: status = Status.FAILED;
            break;
            case FAILED_SUPERSEDED: status = Status.FAILED_SUPERSEDED;
            break;
            default: throw new IllegalArgumentException( "Unexpected enum constant: " + statusEnumInterfaceFile );
        }

        return status;
    }

    protected Set<Status> statusEnumInterfaceFileListToStatusSet(List<StatusEnumInterfaceFile> list) {
        if ( list == null ) {
            return null;
        }

        Set<Status> set = LinkedHashSet.newLinkedHashSet( list.size() );
        for ( StatusEnumInterfaceFile statusEnumInterfaceFile : list ) {
            set.add( statusEnumInterfaceFileToStatus( statusEnumInterfaceFile ) );
        }

        return set;
    }

    protected Interface interfaceFileEnumInterfaceFileToInterface(InterfaceFileEnumInterfaceFile interfaceFileEnumInterfaceFile) {
        if ( interfaceFileEnumInterfaceFile == null ) {
            return null;
        }

        Interface interface1;

        switch ( interfaceFileEnumInterfaceFile ) {
            case NATWEST: interface1 = Interface.NATWEST;
            break;
            case ALLPAY: interface1 = Interface.ALLPAY;
            break;
            case ALLPAY_DD: interface1 = Interface.ALLPAY_DD;
            break;
            case BARCLAYCARD: interface1 = Interface.BARCLAYCARD;
            break;
            case BTECKOH: interface1 = Interface.BTECKOH;
            break;
            case DWP: interface1 = Interface.DWP;
            break;
            case CDER: interface1 = Interface.CDER;
            break;
            case JACOBS: interface1 = Interface.JACOBS;
            break;
            case MARSTON: interface1 = Interface.MARSTON;
            break;
            case VARIANT_BANKING: interface1 = Interface.VARIANT_BANKING;
            break;
            case BTECKOH_REPORT: interface1 = Interface.BTECKOH_REPORT;
            break;
            case CAPS_REPORT: interface1 = Interface.CAPS_REPORT;
            break;
            case OPAL: interface1 = Interface.OPAL;
            break;
            default: throw new IllegalArgumentException( "Unexpected enum constant: " + interfaceFileEnumInterfaceFile );
        }

        return interface1;
    }

    protected Type interfaceFileTypeEnumInterfaceFileToType(InterfaceFileTypeEnumInterfaceFile interfaceFileTypeEnumInterfaceFile) {
        if ( interfaceFileTypeEnumInterfaceFile == null ) {
            return null;
        }

        Type type;

        switch ( interfaceFileTypeEnumInterfaceFile ) {
            case SOURCE: type = Type.SOURCE;
            break;
            case SOURCE_JSON: type = Type.SOURCE_JSON;
            break;
            case TRANSFORMED_JSON: type = Type.TRANSFORMED_JSON;
            break;
            default: throw new IllegalArgumentException( "Unexpected enum constant: " + interfaceFileTypeEnumInterfaceFile );
        }

        return type;
    }

    protected Set<Type> interfaceFileTypeEnumInterfaceFileListToTypeSet(List<InterfaceFileTypeEnumInterfaceFile> list) {
        if ( list == null ) {
            return null;
        }

        Set<Type> set = LinkedHashSet.newLinkedHashSet( list.size() );
        for ( InterfaceFileTypeEnumInterfaceFile interfaceFileTypeEnumInterfaceFile : list ) {
            set.add( interfaceFileTypeEnumInterfaceFileToType( interfaceFileTypeEnumInterfaceFile ) );
        }

        return set;
    }
}
