package uk.gov.hmcts.opal.filehandler.entity;

import jakarta.annotation.Generated;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

/**
 * Static metamodel for {@link uk.gov.hmcts.opal.filehandler.entity.BusinessUnitBankAccountEntity}
 **/
@StaticMetamodel(BusinessUnitBankAccountEntity.class)
@Generated("org.hibernate.processor.HibernateProcessor")
public abstract class BusinessUnitBankAccountEntity_ {

	
	/**
	 * @see #id
	 **/
	public static final String ID = "id";
	
	/**
	 * @see #businessUnitCode
	 **/
	public static final String BUSINESS_UNIT_CODE = "businessUnitCode";
	
	/**
	 * @see #domain
	 **/
	public static final String DOMAIN = "domain";
	
	/**
	 * @see #bankSortCode
	 **/
	public static final String BANK_SORT_CODE = "bankSortCode";
	
	/**
	 * @see #bankAccountNumber
	 **/
	public static final String BANK_ACCOUNT_NUMBER = "bankAccountNumber";
	
	/**
	 * @see #dwpCourtCode
	 **/
	public static final String DWP_COURT_CODE = "dwpCourtCode";

	
	/**
	 * Static metamodel type for {@link uk.gov.hmcts.opal.filehandler.entity.BusinessUnitBankAccountEntity}
	 **/
	public static volatile EntityType<BusinessUnitBankAccountEntity> class_;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.BusinessUnitBankAccountEntity#id}
	 **/
	public static volatile SingularAttribute<BusinessUnitBankAccountEntity, Short> id;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.BusinessUnitBankAccountEntity#businessUnitCode}
	 **/
	public static volatile SingularAttribute<BusinessUnitBankAccountEntity, String> businessUnitCode;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.BusinessUnitBankAccountEntity#domain}
	 **/
	public static volatile SingularAttribute<BusinessUnitBankAccountEntity, Domain> domain;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.BusinessUnitBankAccountEntity#bankSortCode}
	 **/
	public static volatile SingularAttribute<BusinessUnitBankAccountEntity, String> bankSortCode;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.BusinessUnitBankAccountEntity#bankAccountNumber}
	 **/
	public static volatile SingularAttribute<BusinessUnitBankAccountEntity, String> bankAccountNumber;
	
	/**
	 * Static metamodel for attribute {@link uk.gov.hmcts.opal.filehandler.entity.BusinessUnitBankAccountEntity#dwpCourtCode}
	 **/
	public static volatile SingularAttribute<BusinessUnitBankAccountEntity, String> dwpCourtCode;

}

