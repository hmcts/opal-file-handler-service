package uk.gov.hmcts.opal.filehandler.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.google.common.io.Resources;
import java.io.IOException;
import java.net.URL;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jms.UncategorizedJmsException;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessagePostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import uk.gov.hmcts.opal.filehandler.authorisation.FileHandlerPermission;
import uk.gov.hmcts.opal.filehandler.entity.PdplIdentifierType;
import uk.gov.hmcts.opal.filehandler.support.AbstractIntegrationTest;
import uk.gov.hmcts.opal.filehandler.support.UtilBlobStoreService;
import uk.gov.hmcts.opal.logging.integration.dto.PersonalDataProcessingCategory;
import uk.gov.hmcts.opal.logging.integration.messaging.PdpoLogMessage;
import uk.gov.hmcts.opal.logging.integration.messaging.PdpoQueueLogDetails;
import uk.hmcts.zephyr.automation.junit5.annotations.JiraEpic;
import uk.hmcts.zephyr.automation.junit5.annotations.JiraStory;

@Slf4j(topic = "opal.GetInterfaceFilesContentIntegrationTest")
@ActiveProfiles(profiles = {"integration"})
@DisplayName("Get Interface File Content Controller Integration Tests")
@Import(GetInterfaceFilesContentTest.FixedClockConfiguration.class)
class GetInterfaceFilesContentTest extends AbstractIntegrationTest {

    private static final OffsetDateTime FIXED_DATE_TIME = OffsetDateTime.parse("2026-09-29T10:15:30Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_DATE_TIME.toInstant(), ZoneOffset.UTC);
    private static final String USER_IP_ADDRESS = "192.0.2.10";
    private static final String REMOTE_IP_ADDRESS = "198.51.100.20";

    @TestConfiguration
    static class FixedClockConfiguration {

        @Bean
        @Primary
        Clock fixedClock() {
            return FIXED_CLOCK;
        }
    }

    private String urlWithID(long id) {
        return String.format("/interface-files/%d/content", id);
    }

    @Autowired
    protected MockMvc mockMvc;

    @MockitoBean(name = "pdpoJmsTemplate", enforceOverride = true)
    private JmsTemplate pdpoJmsTemplate;

    private static final String bteckohResourcePath = "azure/data/bteckoh-report/2498-MCPLDB-MOJ-Payments-Report-Daily-"
        + "2026-07-06-06-00-18.xlsx";
    private static final String capsResourcePath = "azure/data/caps-report/CapFa.GB.20260701.173024.xml";

    private static UtilBlobStoreService utilBlobStoreService;

    protected void authorizeWithPermission() {
        userStateStub.setupWithNoPermissions();
        userStateStub.addPermissions((short) 1, FileHandlerPermission.VIEW_INTERFACE_FILES);
    }

    protected void authoriseNoPermissions() {
        userStateStub.setupWithNoPermissions();
    }

    protected void assertBlobStorageUnchanged() {
        assertEquals(
            bteckohReportOriginalVersion,
            utilBlobStoreService.getBlobVersion("bteckoh-report", "0f664b85-a5df-4600-9bb3-3b7092ab8718")
        );
        assertEquals(
            capsReportOriginalVersion,
            utilBlobStoreService.getBlobVersion("caps-report", "73c21773-6f49-438d-a760-78f0ffbedf0d")
        );
    }

    private static String bteckohReportOriginalVersion;
    private static String capsReportOriginalVersion;

    @BeforeAll
    public static void setupAzureData() throws IOException {
        utilBlobStoreService = new UtilBlobStoreService();

        URL url = Resources.getResource(bteckohResourcePath);
        byte[] resource = Resources.toByteArray(url);
        bteckohReportOriginalVersion = utilBlobStoreService.storeBlob(
            resource, "bteckoh-report", "0f664b85-a5df-4600-9bb3-3b7092ab8718");

        url = Resources.getResource(capsResourcePath);
        resource = Resources.toByteArray(url);
        capsReportOriginalVersion = utilBlobStoreService.storeBlob(
            resource, "caps-report", "73c21773-6f49-438d-a760-78f0ffbedf0d");
    }

    private ResultActions downloadWithPdplQueueUnavailable() throws Exception {
        authorizeWithPermission();
        userStateStub.isSystemUser(false);
        doThrow(new UncategorizedJmsException("Queue unavailable"))
            .when(pdpoJmsTemplate)
            .convertAndSend(eq("logging-pdpl"), any(PdpoLogMessage.class), any(MessagePostProcessor.class));

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(userStateStub.getBearerToken());
        return mockMvc.perform(get(urlWithID(1L))
            .with(userStateStub.getAuthenticaitonRequestPostProcessor())
            .headers(headers));
    }

    @Sql(
        scripts = "classpath:db/insertData/insert_into_interface_files.sql",
        executionPhase = ExecutionPhase.BEFORE_TEST_CLASS
    )
    @Sql(
        scripts = "classpath:db/deleteData/delete_from_interface_files.sql",
        executionPhase = ExecutionPhase.AFTER_TEST_CLASS
    )
    @TestPropertySource(properties = {
        "launchdarkly.enabled=false",
        "launchdarkly.default-flag-values.release-1c-banking-interfaces=true",
        "launchdarkly.default-flag-values.release-1a-1-3=false",
        "logging-service.pdpl.async.retry-delay=PT0S"
    })
    @Nested
    class FeatureOn {

        @Test
        @DisplayName("OPAL: GET Interface File Content - Allows download on PDPL queue failure before Release 1a-1-3")
        @JiraStory("PO-11857")
        @JiraEpic("PO-2355")
        void get_returnsFileWhenPdplLogCannotBeQueued() throws Exception {
            byte[] expectedBody = Resources.toByteArray(Resources.getResource(bteckohResourcePath));
            downloadWithPdplQueueUnavailable()
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(expectedBody));

            verify(pdpoJmsTemplate, atLeastOnce())
                .convertAndSend(eq("logging-pdpl"), any(PdpoLogMessage.class), any(MessagePostProcessor.class));
        }

        @ParameterizedTest
        @ValueSource(booleans = { false, true })
        @DisplayName("OPAL: GET Interface File Content - Fetches file content from BTECKOH")
        @JiraStory("PO-3948")
        @JiraEpic("PO-3495")
        void get_respondsWith200AndFileContents(boolean isSystemUser) throws Exception {
            authorizeWithPermission(); // Auto enforcement permission
            userStateStub.isSystemUser(isSystemUser);

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(userStateStub.getBearerToken());
            headers.set("X-User-IP", USER_IP_ADDRESS);

            ResultActions res = mockMvc.perform(
                get(urlWithID(1L))
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_JSON)
            );

            URL url = Resources.getResource(bteckohResourcePath);
            byte[] expectedBody = Resources.toByteArray(url);

            res.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(expectedBody));

            if (isSystemUser) {
                verifyNoInteractions(pdpoJmsTemplate);
            } else {
                ArgumentCaptor<PdpoLogMessage> captor = ArgumentCaptor.forClass(PdpoLogMessage.class);
                verify(pdpoJmsTemplate).convertAndSend(eq("logging-pdpl"), captor.capture(),
                    any(MessagePostProcessor.class));

                assertEquals("PDPO", captor.getValue().logType());
                PdpoQueueLogDetails logDetails = captor.getValue().details();
                assertEquals("Interface file - download", logDetails.businessIdentifier());
                assertEquals(PersonalDataProcessingCategory.DISCLOSURE, logDetails.category());
                assertEquals(USER_IP_ADDRESS, logDetails.ipAddress());
                assertEquals(FIXED_DATE_TIME, logDetails.createdAt());
                assertEquals("500000000", logDetails.createdBy().getIdentifier());
                assertEquals(PdplIdentifierType.OPAL_USER_ID, logDetails.createdBy().getType());
                assertNull(logDetails.recipient().getIdentifier());
                assertNull(logDetails.recipient().getType());
                assertEquals(Map.of(PdplIdentifierType.FILE_HANDLER_INTERFACE_FILE.getType(), List.of("1")),
                    logDetails.individuals());
            }

            assertBlobStorageUnchanged();
        }

        @ParameterizedTest
        @ValueSource(booleans = { false, true })
        @DisplayName("OPAL: GET Interface File Content - Fetches file content from CAPS")
        @JiraStory("PO-3948")
        @JiraEpic("PO-3495")
        void get_respondsWith200AndFileContents_CapsContainer(boolean isSystemUser) throws Exception {
            authorizeWithPermission(); // Auto enforcement permission
            userStateStub.isSystemUser(isSystemUser);

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(userStateStub.getBearerToken());

            ResultActions res = mockMvc.perform(
                get(urlWithID(2L))
                    .with(request -> {
                        request.setRemoteAddr(REMOTE_IP_ADDRESS);
                        return request;
                    })
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_JSON)
            );

            URL url = Resources.getResource(capsResourcePath);
            byte[] expectedBody = Resources.toByteArray(url);

            res.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(expectedBody));

            if (isSystemUser) {
                verifyNoInteractions(pdpoJmsTemplate);
            } else {
                ArgumentCaptor<PdpoLogMessage> captor = ArgumentCaptor.forClass(PdpoLogMessage.class);
                verify(pdpoJmsTemplate).convertAndSend(eq("logging-pdpl"), captor.capture(),
                    any(MessagePostProcessor.class));
                assertEquals(REMOTE_IP_ADDRESS, captor.getValue().details().ipAddress());
            }
            assertBlobStorageUnchanged();
        }

        @Test
        @DisplayName("OPAL: GET Interface File Content - Does not create a PDPL log for a system user")
        @JiraStory("PO-8915")
        @JiraEpic("PO-3952")
        void get_systemUserRespondsWith200WithoutPdplLogging() throws Exception {
            userStateStub.setUserState(
                userStateStub.getDefaultUserStateBuilder()
                    .systemUser(true)
                    .build()
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(userStateStub.getBearerToken());

            ResultActions res = mockMvc.perform(
                get(urlWithID(1L))
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_JSON)
            );

            URL url = Resources.getResource(bteckohResourcePath);
            byte[] expectedBody = Resources.toByteArray(url);

            res.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(expectedBody));

            verifyNoInteractions(pdpoJmsTemplate);
            assertBlobStorageUnchanged();
        }

        @ParameterizedTest
        @ValueSource(booleans = { false, true })
        @DisplayName("OPAL: GET Interface File Content - Returns status 404 when IF cannot be found")
        @JiraStory("PO-3948")
        @JiraEpic("PO-3495")
        void get_respondsWith404WhenNotInDB(boolean isSystemUser) throws Exception {
            authorizeWithPermission();
            userStateStub.isSystemUser(isSystemUser);

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(userStateStub.getBearerToken());

            ResultActions res = mockMvc.perform(
                get(urlWithID(1000L))
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            );

            res.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail")
                    .value("Interface file with id 1000 could not be located."));

            verifyNoInteractions(pdpoJmsTemplate);
            assertBlobStorageUnchanged();
        }

        @ParameterizedTest
        @ValueSource(booleans = { false, true })
        @DisplayName("OPAL: GET Interface File Content - Returns status 422 when IF status is invalid")
        @JiraStory("PO-3948")
        @JiraEpic("PO-3495")
        void get_respondsWith422WithInvalidStatus(boolean isSystemUser) throws Exception {
            authorizeWithPermission();
            userStateStub.isSystemUser(isSystemUser);

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(userStateStub.getBearerToken());

            ResultActions res = mockMvc.perform(
                get(urlWithID(3L))
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE)
            );

            res.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail")
                    .value("Interface file with id 3 could not be retrieved as it has an invalid status of:"
                        + " \"FAILED\" only files with status: \"SUCCESS\" can be returned."));

            verifyNoInteractions(pdpoJmsTemplate);
            assertBlobStorageUnchanged();
        }

        @ParameterizedTest
        @ValueSource(booleans = { false, true })
        @DisplayName("OPAL: GET Interface File Content - Returns status 500 when IF Blob is not found")
        @JiraStory("PO-3948")
        @JiraEpic("PO-3495")
        void get_respondsWith500WhenBlobNotFound(boolean isSystemUser) throws Exception {
            authorizeWithPermission();
            userStateStub.isSystemUser(isSystemUser);

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(userStateStub.getBearerToken());

            ResultActions res = mockMvc.perform(
                get(urlWithID(4L))
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE)
            );

            res.andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail")
                    .value("Expected interface file id: 4 to exist in blobstore "
                        + "container: \"bteckoh-report\" with name \"b5fed320-1ad1-47f5-8786-91ba31f1604d\" but "
                        + "this could not be located."));

            verifyNoInteractions(pdpoJmsTemplate);
            assertBlobStorageUnchanged();
        }

        @ParameterizedTest
        @ValueSource(booleans = { false, true })
        @DisplayName("OPAL: GET Interface File Content - Returns status 403 when permissions are missing")
        @JiraStory("PO-3948")
        @JiraEpic("PO-3495")
        void get_respondsWith403WhenPermissionsMissing(boolean isSystemUser) throws Exception {
            authoriseNoPermissions();
            userStateStub.isSystemUser(isSystemUser);

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(userStateStub.getBearerToken());

            ResultActions res = mockMvc.perform(
                get(urlWithID(4L))
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE)
            );

            res.andExpect(status().isForbidden());

            assertBlobStorageUnchanged();
        }
    }

    @Sql(
        scripts = "classpath:db/insertData/insert_into_interface_files.sql",
        executionPhase = ExecutionPhase.BEFORE_TEST_CLASS
    )
    @Sql(
        scripts = "classpath:db/deleteData/delete_from_interface_files.sql",
        executionPhase = ExecutionPhase.AFTER_TEST_CLASS
    )
    @TestPropertySource(properties = {
        "launchdarkly.enabled=false",
        "launchdarkly.default-flag-values.release-1c-banking-interfaces=true",
        "launchdarkly.default-flag-values.release-1a-1-3=true",
        "logging-service.pdpl.async.retry-delay=PT0S"
    })
    @Nested
    class Release1a13Enabled {

        @Test
        @DisplayName("OPAL: GET Interface File Content - Returns 503 when the PDPL log cannot be queued")
        @JiraStory("PO-11857")
        @JiraEpic("PO-2355")
        void get_respondsWith503WhenPdplLogCannotBeQueued() throws Exception {
            downloadWithPdplQueueUnavailable()
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.detail").value("The personal data logging queue is currently unavailable"))
                .andExpect(jsonPath("$.retriable").value(false));
        }
    }

    @TestPropertySource(properties = {
        "launchdarkly.enabled=false",
        "launchdarkly.default-flag-values.release-1c-banking-interfaces=false"
    })
    @Nested
    class FeatureOff {
        @ParameterizedTest
        @ValueSource(booleans = { false, true })
        @DisplayName("PO-3948 - Feature flag off test")
        @JiraStory("PO-3948")
        @JiraEpic("PO-3495")
        void getAllEnforcementAccountTypes_FeatureOff_404(boolean isSystemUser) throws Exception {
            authorizeWithPermission(); // Auto enforcement permission
            userStateStub.isSystemUser(isSystemUser);

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(userStateStub.getBearerToken());

            ResultActions res = mockMvc.perform(
                get(urlWithID(1L))
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_JSON)
            );

            res.andExpect(status().isNotFound());
            verifyNoInteractions(pdpoJmsTemplate);
        }
    }

}
