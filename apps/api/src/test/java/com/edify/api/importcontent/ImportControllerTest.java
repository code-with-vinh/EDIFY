package com.edify.api.importcontent;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ImportControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider tokenProvider;

    @Test
    void allowsStaffPreviewAndDeniesStudentPreview() throws Exception {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "import-staff-" + System.nanoTime());
        var student = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "import-student-" + System.nanoTime());
        String staffToken = TestFixtures.token(tokenProvider, staff, RoleCode.STAFF);
        String studentToken = TestFixtures.token(tokenProvider, student, RoleCode.STUDENT);
        var file = new MockMultipartFile("file", "vocab.txt", "text/plain", validVocabularyTxt().getBytes());

        mockMvc.perform(multipart("/api/v1/staff/import/preview")
                        .file(file)
                        .param("contentType", "VOCABULARY")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.job.totalRows").value(1));

        mockMvc.perform(multipart("/api/v1/staff/import/preview")
                        .file(file)
                        .param("contentType", "VOCABULARY")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffConfirmImportKeepsSelectedPremiumAccess() throws Exception {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "import-premium-staff-" + System.nanoTime());
        String staffToken = TestFixtures.token(tokenProvider, staff, RoleCode.STAFF);
        var file = new MockMultipartFile("file", "premium-vocab.txt", "text/plain", validVocabularyTxt().getBytes());

        String previewJson = mockMvc.perform(multipart("/api/v1/staff/import/preview")
                        .file(file)
                        .param("contentType", "VOCABULARY")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long importJobId = Long.valueOf(previewJson.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(post("/api/v1/staff/import/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "importJobId": %d,
                                  "importMode": "PARTIAL",
                                  "accessLabel": "PREMIUM",
                                  "rowCorrections": []
                                }
                                """.formatted(importJobId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdDrafts[0].accessLabel").value("PREMIUM"));
    }

    private String validVocabularyTxt() {
        return "word=Allocate;meaning=phan bo;pronunciation=/a/;example=Allocate time;exampleMeaning=Phan bo thoi gian;level=A2";
    }
}
