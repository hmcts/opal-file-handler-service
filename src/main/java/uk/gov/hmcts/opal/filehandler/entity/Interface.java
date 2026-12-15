package uk.gov.hmcts.opal.filehandler.entity;

import lombok.Getter;
import uk.gov.hmcts.opal.filehandler.service.AllpayInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.BTEckohInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.BTEckohReportInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.BarclaycardInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.CapsReportInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.CderInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.DWPInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.InterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.JacobsInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.MarstonInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.NatWestInterfaceFileProcessorService;
import uk.gov.hmcts.opal.filehandler.service.VariantBankingFileProcessorService;
import uk.gov.hmcts.opal.generated.model.InterfaceFileEnumInterfaceFile;

@Getter
public enum Interface {
    NATWEST("NatWestBaisFileBaisFileProcessorConfig", NatWestInterfaceFileProcessorService.class, true),
    ALLPAY("AllpayBaisFileBaisFileProcessorConfig", AllpayInterfaceFileProcessorService.class, true),
    ALLPAY_DD(null, AllpayInterfaceFileProcessorService.class, true),
    BARCLAYCARD("BarclaycardBaisFileProcessorConfig", BarclaycardInterfaceFileProcessorService.class, true),
    BTECKOH("BTEckohBaisFileProcessorConfig", BTEckohInterfaceFileProcessorService.class, true),
    DWP("dwpBaisFileProcessorConfig", DWPInterfaceFileProcessorService.class, true),
    CDER("cderBaisFileProcessorConfig", CderInterfaceFileProcessorService.class, true),
    JACOBS("JacobsBaisFileProcessorConfig", JacobsInterfaceFileProcessorService.class, true),
    MARSTON("marstonBaisFileBaisFileProcessorConfig", MarstonInterfaceFileProcessorService.class, true),
    BTECKOH_REPORT("BTEckohReportBaisFileProcessorConfig", BTEckohReportInterfaceFileProcessorService.class, true),
    CAPS_REPORT("capsReportBaisFileProcessorConfig", CapsReportInterfaceFileProcessorService.class, true),
    VARIANT_BANKING("variantBankingFileProcessorConfiguration", VariantBankingFileProcessorService.class, true),
    OPAL(null, InterfaceFileProcessorService.class, true),
    VPFPO(null, null, false),
    ALLPAY_OUT(null, null, false);

    private final String configComponentName;
    private final Class<? extends InterfaceFileProcessorService> processorServiceClass;
    private final boolean interfaceFileViewable;

    Interface(String configComponentName, Class<? extends InterfaceFileProcessorService> processorServiceClass,
        boolean interfaceFileViewable) {
        this.configComponentName = configComponentName;
        this.processorServiceClass = processorServiceClass;
        this.interfaceFileViewable = interfaceFileViewable;
    }

    public static Interface valueOf(InterfaceFileEnumInterfaceFile interfaceFileEnumInterfaceFile) {
        return Interface.valueOf(interfaceFileEnumInterfaceFile.name());
    }
}
