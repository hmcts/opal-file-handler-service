package uk.gov.hmcts.opal.filehandler.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.context.jdbc.Sql.ExecutionPhase.AFTER_TEST_CLASS;
import static org.springframework.test.context.jdbc.Sql.ExecutionPhase.BEFORE_TEST_CLASS;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import uk.gov.hmcts.opal.common.user.authorisation.model.Domain;
import uk.gov.hmcts.opal.filehandler.authorisation.FileHandlerPermission;
import uk.gov.hmcts.opal.filehandler.support.AbstractIntegrationTest;
import uk.gov.hmcts.opal.generated.model.DomainEnumTypes;
import uk.gov.hmcts.opal.generated.model.GetInterfaceFiles200Response;
import uk.gov.hmcts.opal.generated.model.InterfaceFileEnumInterfaceFile;
import uk.gov.hmcts.opal.generated.model.InterfaceFileObjectInterfaceFile;
import uk.gov.hmcts.opal.generated.model.InterfaceFileTypeEnumInterfaceFile;
import uk.gov.hmcts.opal.generated.model.StatusEnumInterfaceFile;
import uk.hmcts.zephyr.automation.junit5.annotations.JiraEpic;
import uk.hmcts.zephyr.automation.junit5.annotations.JiraStory;

@Slf4j(topic = "opal.GetInterfaceFilesTest")
@DisplayName("Get Interface Files Integration Tests")
public class GetInterfaceFilesTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    private static final String URL = "/interface-files";

    @TestPropertySource(properties = {
        "launchdarkly.enabled=false",
        "launchdarkly.default-flag-values.release-1c-banking-interfaces=true"
    })
    @Sql(scripts = "classpath:db/insertData/insert_into_interface_files.sql", executionPhase = BEFORE_TEST_CLASS)
    @Sql(scripts = "classpath:db/deleteData/delete_from_interface_files.sql", executionPhase = AFTER_TEST_CLASS)
    @Nested
    class FeatureOn {

        @DisplayName("PO-3947 - Returns interface files correctly")
        @JiraStory("PO-3947")
        @JiraStory("PO-8669")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void returnsAllInterfaceFiles_200(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken()));

            String body = result.andReturn().getResponse().getContentAsString();
            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });
            List<InterfaceFileObjectInterfaceFile> interfaceFiles = response.getInterfaceFiles();
            UUID failedFilestoreUuid = UUID.fromString("a5695e1e-bd9f-4a5b-ae15-9deeed2d1384");
            LocalDateTime failedFileCreatedDate = LocalDateTime.of(2026, 1, 4, 12, 30, 0);
            // Just picking one row we know is there and checking that all fields are correct
            // THe other tests will test the filtering on the endpoint
            InterfaceFileObjectInterfaceFile failedFile = interfaceFiles.stream()
                .filter(f -> f.getFilestoreUuid().equals(failedFilestoreUuid))
                .findAny()
                .orElse(null);

            assertThat(interfaceFiles)
                .extracting(InterfaceFileObjectInterfaceFile::getSource)
                .containsOnly(InterfaceFileEnumInterfaceFile.ANT_CSV, InterfaceFileEnumInterfaceFile.VPFPO,
                    InterfaceFileEnumInterfaceFile.BTECKOH_REPORT, InterfaceFileEnumInterfaceFile.CAPS_REPORT);
            assertAll(
                () -> assertNotNull(failedFile),
                () -> assertEquals(InterfaceFileEnumInterfaceFile.OPAL, failedFile.getTarget()),
                () -> assertEquals(InterfaceFileEnumInterfaceFile.BTECKOH_REPORT, failedFile.getSource()),
                () -> assertEquals(InterfaceFileTypeEnumInterfaceFile.SOURCE, failedFile.getType()),
                () -> assertEquals(DomainEnumTypes.FILE_HANDLER, failedFile.getDomain()),
                () -> assertEquals(StatusEnumInterfaceFile.FAILED, failedFile.getStatus()),
                () -> assertEquals("2500-Payments-Report-Daily.xlsx", failedFile.getFileName()),
                () -> assertEquals("{\"error\":\"malformed xlsx\"}", failedFile.getErrors()),
                () -> assertEquals(failedFileCreatedDate, failedFile.getCreatedDatetime()),
                () -> assertNull(failedFile.getChecksum()));
        }

        @DisplayName("PO-8669 - Returns the associated business units for each interface file")
        @JiraStory("PO-8669")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void returnsAssociatedBusinessUnitsForEachInterfaceFile_200(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken()));

            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
            GetInterfaceFiles200Response response = objectMapper.readValue(
                result.andReturn().getResponse().getContentAsString(), new TypeReference<>() {
                });

            List<InterfaceFileObjectInterfaceFile> interfaceFiles = response.getInterfaceFiles();
            assertThat(interfaceFiles).isNotEmpty().allSatisfy(interfaceFile ->
                assertThat(interfaceFile.getBusinessUnitIds()).isNotNull());

            InterfaceFileObjectInterfaceFile fileWithMultipleBusinessUnits = interfaceFiles.stream()
                .filter(file -> file.getInterfaceFileId().equals(10L))
                .findFirst()
                .orElseThrow();
            assertThat(fileWithMultipleBusinessUnits.getBusinessUnitIds())
                .containsExactly((short) 1, (short) 2, (short) 3);
        }

        @DisplayName("PO-3947 - Filters interface files correctly by status and source")
        @JiraStory("PO-3947")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void filtersInterfaceFilesCorrectlyBySourceAndStatus_200(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
                    .param("source", InterfaceFileEnumInterfaceFile.CAPS_REPORT.getValue())
                    .param("status", StatusEnumInterfaceFile.SUCCESS.getValue()));

            String body = result.andReturn().getResponse().getContentAsString();
            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });

            assertThat(response.getInterfaceFiles()).hasSizeGreaterThanOrEqualTo(1);
            assertThat(response.getInterfaceFiles()).allMatch(
                i -> i.getStatus() == StatusEnumInterfaceFile.SUCCESS
                    && i.getSource() == InterfaceFileEnumInterfaceFile.CAPS_REPORT);
        }

        @DisplayName("PO-3947 - Filters interface files correctly by target and type")
        @JiraStory("PO-3947")
        @JiraStory("PO-8669")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void filtersInterfaceFilesCorrectlyByTargetAndType_200(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
                    .param("target", InterfaceFileEnumInterfaceFile.OPAL.getValue())
                    .param("type", String.join(",",
                        InterfaceFileTypeEnumInterfaceFile.SOURCE.getValue(),
                        InterfaceFileTypeEnumInterfaceFile.SOURCE_JSON.getValue())));

            String body = result.andReturn().getResponse().getContentAsString();
            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });

            List<InterfaceFileObjectInterfaceFile> interfaceFiles = response.getInterfaceFiles();
            assertThat(interfaceFiles).allMatch(
                i -> i.getTarget() == InterfaceFileEnumInterfaceFile.OPAL);
            assertThat(interfaceFiles).anyMatch(
                i -> i.getType() == InterfaceFileTypeEnumInterfaceFile.SOURCE);
            assertThat(interfaceFiles).anyMatch(
                i -> i.getType() == InterfaceFileTypeEnumInterfaceFile.SOURCE_JSON);
            assertThat(interfaceFiles).noneMatch(
                i -> i.getType() == InterfaceFileTypeEnumInterfaceFile.TRANSFORMED_JSON);
        }


        @DisplayName("PO-3947 - Filters interface files correctly by domain")
        @JiraStory("PO-3947")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void filtersInterfaceFilesCorrectlyByDomain_200(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
                    .param("domain", DomainEnumTypes.FINES.getValue()));

            String body = result.andReturn().getResponse().getContentAsString();
            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });

            assertThat(response.getInterfaceFiles()).hasSizeGreaterThanOrEqualTo(1);
            assertThat(response.getInterfaceFiles()).allMatch(i -> i.getDomain() == DomainEnumTypes.FINES);
        }

        @DisplayName("Only returns files in permitted domains")
        @JiraEpic("PO-3947")
        @JiraStory("PO-8686")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void returnsOnlyPermittedDomainFiles(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();

            // The stub shares its business-unit list across domains; leave the permission only in FINES.
            userStateStub.getUserState().getDomains().get(Domain.FILE_HANDLING).setBusinessUnitUsers(List.of());
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken()));

            String body = result.andReturn().getResponse().getContentAsString();
            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });

            assertThat(response.getInterfaceFiles())
                .extracting(InterfaceFileObjectInterfaceFile::getInterfaceFileId)
                .containsExactlyInAnyOrder(10L, 12L, 14L);
            assertThat(response.getInterfaceFiles()).allMatch(file -> file.getDomain() == DomainEnumTypes.FINES);
        }

        @DisplayName("PO-3947 - Filters interface files correctly by to and from dates")
        @JiraStory("PO-3947")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void filtersInterfaceFilesCorrectlyByDates_200(boolean isSystemUser) throws Exception {
            LocalDateTime fromDate = LocalDateTime.of(2025, Month.DECEMBER, 30, 0, 0);
            LocalDateTime toDate = LocalDateTime.of(2026, Month.JANUARY, 4, 12, 30);

            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
                    .param("from_date", fromDate.toString())
                    .param("to_date", toDate.toString()));

            String body = result.andReturn().getResponse().getContentAsString();
            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });

            assertThat(response.getInterfaceFiles()).hasSizeGreaterThanOrEqualTo(1);
            assertThat(response.getInterfaceFiles()).allMatch(i -> {
                LocalDateTime createdDate = i.getCreatedDatetime();
                return (createdDate.equals(fromDate) || createdDate.isAfter(fromDate))
                    && (createdDate.equals(toDate) || createdDate.isBefore(toDate));
            });
        }

        @DisplayName("PO-3947 - Filters interface files correctly by not_status")
        @JiraStory("PO-3947")
        @JiraStory("PO-8669")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void filtersInterfaceFilesCorrectlyByNotStatus_200(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            List<StatusEnumInterfaceFile> notStatuses =
                List.of(StatusEnumInterfaceFile.SUCCESS, StatusEnumInterfaceFile.FAILED);
            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
                    .param("not_status", String.join(",",
                        StatusEnumInterfaceFile.SUCCESS.getValue(),
                        StatusEnumInterfaceFile.FAILED.getValue()))
            );

            String body = result.andReturn().getResponse().getContentAsString();
            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });

            List<StatusEnumInterfaceFile> statusesReturned = response.getInterfaceFiles()
                .stream()
                .map(InterfaceFileObjectInterfaceFile::getStatus)
                .toList();
            assertThat(statusesReturned).hasSizeGreaterThanOrEqualTo(1);
            assertThat(statusesReturned).isNotIn(
                List.of(StatusEnumInterfaceFile.SUCCESS, StatusEnumInterfaceFile.FAILED));
        }

        @DisplayName("PO-3947 - Filters interface files correctly by not_target")
        @JiraStory("PO-3947")
        @JiraStory("PO-8669")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void filtersInterfaceFilesCorrectlyByNotTarget_200(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
                    .param("not_target", InterfaceFileEnumInterfaceFile.OPAL.toString()));

            String body = result.andReturn().getResponse().getContentAsString();
            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });

            List<InterfaceFileObjectInterfaceFile> interfaceFiles = response.getInterfaceFiles();
            assertThat(interfaceFiles).hasSizeGreaterThanOrEqualTo(1);
            assertThat(interfaceFiles).noneMatch(i -> i.getTarget() == InterfaceFileEnumInterfaceFile.OPAL);
        }

        @DisplayName("PO-3947 - Filters interface files correctly by business_unit_code")
        @JiraStory("PO-3947")
        @JiraStory("PO-8669")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void filtersInterfaceFilesCorrectlyByBusinessUnitCode_200(boolean isSystemUser) throws Exception {

            short businessUnitId = 1;

            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
                    .param("business_unit_id", String.valueOf(businessUnitId)));

            String body = result.andReturn().getResponse().getContentAsString();

            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
                });

            List<InterfaceFileObjectInterfaceFile> interfaceFiles = response.getInterfaceFiles();

            assertThat(interfaceFiles).isNotEmpty();

            assertThat(interfaceFiles)
                .allMatch(i -> i.getBusinessUnitIds().contains(businessUnitId));
        }

        @DisplayName("PO-3947 – Forbidden without View Interface Files permission")
        @JiraStory("PO-3947")
        @JiraEpic("PO-3495")
        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void forbiddenWithoutInterfaceFilesPermission_403(boolean isSystemUser) throws Exception {
            userStateStub.setupWithNoPermissions();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
            );

            result.andExpect(status().isForbidden());
        }

        @JiraEpic("PO-7459")
        @JiraStory("PO-10352")
        @ParameterizedTest
        @DisplayName("Filters interface files correctly by interface_file_viewable = true")
        @ValueSource(booleans = {false, true})
        void filtersInterfaceFilesCorrectlyByInterfaceFileViewable_true_200(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
                    .param("interface_file_viewable", String.valueOf(Boolean.TRUE)));

            String body = result.andReturn().getResponse().getContentAsString();

            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });

            List<InterfaceFileObjectInterfaceFile> interfaceFiles = response.getInterfaceFiles();

            assertThat(interfaceFiles)
                .extracting(InterfaceFileObjectInterfaceFile::getSource)
                .contains(InterfaceFileEnumInterfaceFile.ANT_CSV);
            assertThat(interfaceFiles)
                .allSatisfy(file -> {
                    assertThat(file.getSource())
                        .isNotEqualTo(InterfaceFileEnumInterfaceFile.VPFPO);

                    assertThat(file.getStatus()).isNotIn(
                        StatusEnumInterfaceFile.FAILED_SUPERSEDED,
                        StatusEnumInterfaceFile.DUPLICATE,
                        StatusEnumInterfaceFile.SUPERSEDED
                    );

                    assertThat(file.getType())
                        .isNotEqualTo(InterfaceFileTypeEnumInterfaceFile.SOURCE_JSON);
                });
            assertThat(interfaceFiles)
                .extracting(InterfaceFileObjectInterfaceFile::getInterfaceFileId)
                .doesNotContain(16L, 17L, 18L, 19L, 20L);
        }

        @JiraEpic("PO-7459")
        @JiraStory("PO-10352")
        @ParameterizedTest
        @DisplayName("Filters interface files correctly by interface_file_viewable = false")
        @ValueSource(booleans = {false, true})
        void filtersInterfaceFilesCorrectlyByInterfaceFileViewable_false_200(boolean isSystemUser) throws Exception {
            setupAuthorisedUser();
            userStateStub.isSystemUser(isSystemUser);

            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken())
                    .param("interface_file_viewable", String.valueOf(Boolean.FALSE)));

            String body = result.andReturn().getResponse().getContentAsString();

            result.andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

            GetInterfaceFiles200Response response = objectMapper.readValue(body, new TypeReference<>() {
            });

            List<InterfaceFileObjectInterfaceFile> interfaceFiles = response.getInterfaceFiles();

            assertThat(interfaceFiles)
                .extracting(InterfaceFileObjectInterfaceFile::getInterfaceFileId)
                .containsExactlyInAnyOrder(16L, 17L, 18L, 19L, 20L);
            assertThat(interfaceFiles)
                .extracting(InterfaceFileObjectInterfaceFile::getSource)
                .contains(InterfaceFileEnumInterfaceFile.VPFPO)
                .doesNotContain(InterfaceFileEnumInterfaceFile.ANT_CSV);
            assertThat(interfaceFiles)
                .allSatisfy(file -> assertThat(file).satisfiesAnyOf(
                    f -> assertThat(f.getSource())
                        .isEqualTo(InterfaceFileEnumInterfaceFile.VPFPO),
                    f -> assertThat(f.getStatus()).isIn(
                        StatusEnumInterfaceFile.FAILED_SUPERSEDED,
                        StatusEnumInterfaceFile.DUPLICATE,
                        StatusEnumInterfaceFile.SUPERSEDED
                    )
                ));
            assertThat(interfaceFiles)
                .extracting(InterfaceFileObjectInterfaceFile::getType)
                .contains(InterfaceFileTypeEnumInterfaceFile.SOURCE_JSON);
        }
    }

    @TestPropertySource(properties = {
        "launchdarkly.enabled=false",
        "launchdarkly.default-flag-values.release-1c-banking-interfaces=false"
    })
    @Nested
    class FeatureOff {

        @Test
        @DisplayName("PO-3947 - Feature flag off test")
        @JiraStory("PO-3947")
        @JiraStory("PO-8669")
        @JiraEpic("PO-3495")
        void getInterfaceFiles_FeatureOff_404() throws Exception {
            setupAuthorisedUser();
            ResultActions result = mockMvc.perform(
                get(URL)
                    .with(userStateStub.getAuthenticaitonRequestPostProcessor())
                    .header(HttpHeaders.AUTHORIZATION, userStateStub.getBearerToken()));

            result.andExpect(status().isNotFound());
        }
    }

    private void setupAuthorisedUser() {
        userStateStub.setupWithNoPermissions();
        userStateStub.addPermissions((short) 1, FileHandlerPermission.VIEW_INTERFACE_FILES);
    }
}
