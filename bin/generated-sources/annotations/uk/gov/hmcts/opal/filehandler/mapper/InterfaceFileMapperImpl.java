package uk.gov.hmcts.opal.filehandler.mapper;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.generated.model.DomainEnumTypes;
import uk.gov.hmcts.opal.generated.model.InterfaceFileEnumInterfaceFile;
import uk.gov.hmcts.opal.generated.model.InterfaceFileObjectInterfaceFile;
import uk.gov.hmcts.opal.generated.model.InterfaceFileTypeEnumInterfaceFile;
import uk.gov.hmcts.opal.generated.model.StatusEnumInterfaceFile;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-11-23T09:42:28+0000",
    comments = "version: 1.6.3, compiler: Eclipse JDT (IDE) 3.46.200.v20261008-1115, environment: Java 25.0.4.1 (Eclipse Adoptium)"
)
@Component
public class InterfaceFileMapperImpl implements InterfaceFileMapper {

    @Override
    public InterfaceFileObjectInterfaceFile toInterfaceFileObject(InterfaceFileEntity interfaceFile) {
        if ( interfaceFile == null ) {
            return null;
        }

        InterfaceFileObjectInterfaceFile.Builder interfaceFileObjectInterfaceFile = InterfaceFileObjectInterfaceFile.builder();

        interfaceFileObjectInterfaceFile.domain( domainToDomainEnumTypes( interfaceFile.getOpalDomain() ) );
        interfaceFileObjectInterfaceFile.businessUnitIds( shortArrayToShortList( interfaceFile.getBusinessUnitId() ) );
        interfaceFileObjectInterfaceFile.interfaceFileId( interfaceFile.getInterfaceFileId() );
        interfaceFileObjectInterfaceFile.fileName( interfaceFile.getFileName() );
        interfaceFileObjectInterfaceFile.filestoreUuid( interfaceFile.getFilestoreUuid() );
        interfaceFileObjectInterfaceFile.checksum( interfaceFile.getChecksum() );
        interfaceFileObjectInterfaceFile.source( interfaceToInterfaceFileEnumInterfaceFile( interfaceFile.getSource() ) );
        interfaceFileObjectInterfaceFile.target( interfaceToInterfaceFileEnumInterfaceFile( interfaceFile.getTarget() ) );
        interfaceFileObjectInterfaceFile.type( typeToInterfaceFileTypeEnumInterfaceFile( interfaceFile.getType() ) );
        interfaceFileObjectInterfaceFile.status( statusToStatusEnumInterfaceFile( interfaceFile.getStatus() ) );
        interfaceFileObjectInterfaceFile.createdDatetime( interfaceFile.getCreatedDatetime() );
        interfaceFileObjectInterfaceFile.errors( interfaceFile.getErrors() );

        return interfaceFileObjectInterfaceFile.build();
    }

    protected DomainEnumTypes domainToDomainEnumTypes(Domain domain) {
        if ( domain == null ) {
            return null;
        }

        DomainEnumTypes domainEnumTypes;

        switch ( domain ) {
            case FINES: domainEnumTypes = DomainEnumTypes.FINES;
            break;
            case CONFISCATION: domainEnumTypes = DomainEnumTypes.CONFISCATION;
            break;
            case MAINTENANCE: domainEnumTypes = DomainEnumTypes.MAINTENANCE;
            break;
            case FILE_HANDLER: domainEnumTypes = DomainEnumTypes.FILE_HANDLER;
            break;
            default: throw new IllegalArgumentException( "Unexpected enum constant: " + domain );
        }

        return domainEnumTypes;
    }

    protected List<Short> shortArrayToShortList(Short[] shortArray) {
        if ( shortArray == null ) {
            return null;
        }

        List<Short> list = new ArrayList<Short>( shortArray.length );
        for ( Short short1 : shortArray ) {
            list.add( short1 );
        }

        return list;
    }

    protected InterfaceFileEnumInterfaceFile interfaceToInterfaceFileEnumInterfaceFile(Interface interface1) {
        if ( interface1 == null ) {
            return null;
        }

        InterfaceFileEnumInterfaceFile interfaceFileEnumInterfaceFile;

        switch ( interface1 ) {
            case NATWEST: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.NATWEST;
            break;
            case ALLPAY: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.ALLPAY;
            break;
            case ALLPAY_DD: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.ALLPAY_DD;
            break;
            case BARCLAYCARD: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.BARCLAYCARD;
            break;
            case BTECKOH: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.BTECKOH;
            break;
            case DWP: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.DWP;
            break;
            case CDER: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.CDER;
            break;
            case JACOBS: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.JACOBS;
            break;
            case MARSTON: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.MARSTON;
            break;
            case BTECKOH_REPORT: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.BTECKOH_REPORT;
            break;
            case CAPS_REPORT: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.CAPS_REPORT;
            break;
            case VARIANT_BANKING: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.VARIANT_BANKING;
            break;
            case OPAL: interfaceFileEnumInterfaceFile = InterfaceFileEnumInterfaceFile.OPAL;
            break;
            default: throw new IllegalArgumentException( "Unexpected enum constant: " + interface1 );
        }

        return interfaceFileEnumInterfaceFile;
    }

    protected InterfaceFileTypeEnumInterfaceFile typeToInterfaceFileTypeEnumInterfaceFile(Type type) {
        if ( type == null ) {
            return null;
        }

        InterfaceFileTypeEnumInterfaceFile interfaceFileTypeEnumInterfaceFile;

        switch ( type ) {
            case SOURCE: interfaceFileTypeEnumInterfaceFile = InterfaceFileTypeEnumInterfaceFile.SOURCE;
            break;
            case SOURCE_JSON: interfaceFileTypeEnumInterfaceFile = InterfaceFileTypeEnumInterfaceFile.SOURCE_JSON;
            break;
            case TRANSFORMED_JSON: interfaceFileTypeEnumInterfaceFile = InterfaceFileTypeEnumInterfaceFile.TRANSFORMED_JSON;
            break;
            default: throw new IllegalArgumentException( "Unexpected enum constant: " + type );
        }

        return interfaceFileTypeEnumInterfaceFile;
    }

    protected StatusEnumInterfaceFile statusToStatusEnumInterfaceFile(Status status) {
        if ( status == null ) {
            return null;
        }

        StatusEnumInterfaceFile statusEnumInterfaceFile;

        switch ( status ) {
            case DUPLICATE: statusEnumInterfaceFile = StatusEnumInterfaceFile.DUPLICATE;
            break;
            case INGESTED: statusEnumInterfaceFile = StatusEnumInterfaceFile.INGESTED;
            break;
            case SUCCESS: statusEnumInterfaceFile = StatusEnumInterfaceFile.SUCCESS;
            break;
            case SUCCESS_NO_TRANSACTIONS: statusEnumInterfaceFile = StatusEnumInterfaceFile.SUCCESS_NO_TRANSACTIONS;
            break;
            case SUPERSEDED: statusEnumInterfaceFile = StatusEnumInterfaceFile.SUPERSEDED;
            break;
            case FAILED: statusEnumInterfaceFile = StatusEnumInterfaceFile.FAILED;
            break;
            case FAILED_SUPERSEDED: statusEnumInterfaceFile = StatusEnumInterfaceFile.FAILED_SUPERSEDED;
            break;
            default: throw new IllegalArgumentException( "Unexpected enum constant: " + status );
        }

        return statusEnumInterfaceFile;
    }
}
