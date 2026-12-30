package com.edify.api.importcontent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ImportPreviewServiceTest {

    @Autowired private ImportPreviewService previewService;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void rejectsUnsupportedAndEmptyFilesAndDispatchesTxtParser() {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "preview-" + System.nanoTime());

        assertThatThrownBy(() -> previewService.preview(
                ImportContentType.VOCABULARY,
                new MockMultipartFile("file", "bad.csv", "text/csv", "word,meaning".getBytes()),
                staff.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Supported");

        assertThatThrownBy(() -> previewService.preview(
                ImportContentType.VOCABULARY,
                new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]),
                staff.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty");

        var response = previewService.preview(
                ImportContentType.VOCABULARY,
                new MockMultipartFile("file", "vocab.txt", "text/plain", validVocabularyTxt().getBytes()),
                staff.getId());

        assertThat(response.job().totalRows()).isEqualTo(1);
        assertThat(response.rows()).singleElement().satisfies(row -> assertThat(row.status()).isEqualTo(ImportRowStatus.VALID));
    }

    private String validVocabularyTxt() {
        return "word=Allocate;meaning=phan bo;pronunciation=/a/;example=Allocate time;exampleMeaning=Phan bo thoi gian;level=A2;topic=Work";
    }
}
