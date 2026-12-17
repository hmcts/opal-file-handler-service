package uk.gov.hmcts.opal.filehandler.service.generation;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestDto;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;

@Component
public class AllPayOutFileGeneratorImpl implements AllPayOutFileGenerator {
    private static String BLANK_FIELD = "BLANK";

    private static class FieldLengths {
        static final int ALLPAY_CLIENT_CODE = 4;
        static final int ACCOUNT_NO = 16;
        static final int DEBTOR_TITLE_AND_INITIALS = 20;
        static final int DEBTOR_SURNAME = 19;
        static final int NAME_ON_CARD = 27;
        static final int ADDRESS_LINE = 40;
        static final int POST_CODE = 8;
    }


    @Override
    public byte[] generate(PaymentCardRequestsDto request) {
        StringBuilder builder = new StringBuilder();

        List<PaymentCardRequestDto> cardRequests = request.paymentCardRequests();
        for (PaymentCardRequestDto cardRequest: cardRequests) {
            builder.append(createField(cardRequest.allpayClientCode(), FieldLengths.ALLPAY_CLIENT_CODE));
            builder.append(createField(cardRequest.accountNumber(), FieldLengths.ACCOUNT_NO));
            builder.append(createField(cardRequest.debtorTitleInitials(), FieldLengths.DEBTOR_TITLE_AND_INITIALS));
            builder.append(createField(cardRequest.debtorName(), FieldLengths.DEBTOR_SURNAME));
            builder.append(createField(cardRequest.nameOnCard(), FieldLengths.NAME_ON_CARD));
            builder.append(createField(cardRequest.addressLine1(), FieldLengths.ADDRESS_LINE));
            builder.append(createField(cardRequest.addressLine2(), FieldLengths.ADDRESS_LINE));
            builder.append(createField(cardRequest.addressLine3(), FieldLengths.ADDRESS_LINE));
            builder.append(createField(cardRequest.addressLine4(), FieldLengths.ADDRESS_LINE));
            builder.append(createField(cardRequest.postcode(), FieldLengths.POST_CODE));
            if (cardRequest != cardRequests.getLast()) {
                builder.append(System.lineSeparator());
            }
        }

        return builder.toString().getBytes(StandardCharsets.US_ASCII);
    }

    private String createField(String value, int length) {
        if (value == null || value.isBlank() ) {
            value = BLANK_FIELD;
        }
        value = StringUtils.rightPad(value, length);
        return StringUtils.left(value, length);
    }
}
