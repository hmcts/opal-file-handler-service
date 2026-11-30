package uk.gov.hmcts.opal.filehandler.entity;

import jakarta.annotation.Generated;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.SetAttribute;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Static metamodel for {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity}
 **/
@StaticMetamodel(InterfaceFileEntity.class)
@Generated("org.hibernate.processor.HibernateProcessor")
public abstract class InterfaceFileEntity_ {

	
	/**
	 * @see #interfaceFileId
	 **/
	public static final String INTERFACE_FILE_ID = "interfaceFileId";
	
	/**
	 * @see #source
	 **/
	public static final String SOURCE = "source";
	
	/**
	 * @see #target
	 **/
	public static final String TARGET = "target";
	
	/**
	 * @see #type
	 **/
	public static final String TYPE = "type";
	
	/**
	 * @see #opalDomain
	 **/
	public static final String OPAL_DOMAIN = "opalDomain";
	
	/**
	 * @see #fileName
	 **/
	public static final String FILE_NAME = "fileName";
	
	/**
	 * @see #filestoreUuid
	 **/
	public static final String FILESTORE_UUID = "filestoreUuid";
	
	/**
	 * @see #checksum
	 **/
	public static final String CHECKSUM = "checksum";
	
	/**
	 * @see #status
	 **/
	public static final String STATUS = "status";
	
	/**
	 * @see #createdDatetime
	 **/
	public static final String CREATED_DATETIME = "createdDatetime";
	
	/**
	 * @see #errors
	 **/
	public static final String ERRORS = "errors";
	
	/**
	 * @see #businessUnitId
	 **/
	public static final String BUSINESS_UNIT_ID = "businessUnitId";
	
	/**
	 * @see #paymentType
	 **/
	public static final String PAYMENT_TYPE = "paymentType";
	
	/**
	 * @see #relatedInterfaceFile
	 **/
	public static final String RELATED_INTERFACE_FILE = "relatedInterfaceFile";
	
	/**
	 * @see #childRelatedInterfaceFiles
	 **/
	public static final String CHILD_RELATED_INTERFACE_FILES = "childRelatedInterfaceFiles";
	
	/**
	 * @see #createdBy
	 **/
	public static final String CREATED_BY = "createdBy";

	
	/**
	 * Static metamodel type for {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity}
	 **/
	public static volatile EntityType<InterfaceFileEntity> class_;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#interfaceFileId}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, Long> interfaceFileId;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#source}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, Interface> source;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#target}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, Interface> target;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#type}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, Type> type;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#opalDomain}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, Domain> opalDomain;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#fileName}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, String> fileName;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#filestoreUuid}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, UUID> filestoreUuid;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#checksum}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, String> checksum;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#status}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, Status> status;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#createdDatetime}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, LocalDateTime> createdDatetime;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#errors}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, String> errors;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#businessUnitId}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, Short[]> businessUnitId;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#paymentType}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, PaymentType> paymentType;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#relatedInterfaceFile}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, InterfaceFileEntity> relatedInterfaceFile;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#childRelatedInterfaceFiles}
	 **/
	public static volatile SetAttribute<InterfaceFileEntity, InterfaceFileEntity> childRelatedInterfaceFiles;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity#createdBy}
	 **/
	public static volatile SingularAttribute<InterfaceFileEntity, Long> createdBy;

}

