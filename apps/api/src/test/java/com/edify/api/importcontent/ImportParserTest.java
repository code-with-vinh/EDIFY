package com.edify.api.importcontent;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;

import com.edify.api.importcontent.parser.DocxImportParser;
import com.edify.api.importcontent.parser.TxtImportParser;
import com.edify.api.importcontent.parser.XlsxImportParser;

class ImportParserTest {

    @Test
    void parsesXlsxDocxAndTxtFixtures() throws Exception {
        assertThat(new TxtImportParser().parse(new ByteArrayInputStream(txt().getBytes()), ImportContentType.VOCABULARY))
                .singleElement()
                .satisfies(row -> assertThat(row.payload()).containsEntry("word", "Allocate"));

        assertThat(new XlsxImportParser().parse(new ByteArrayInputStream(xlsx()), ImportContentType.VOCABULARY))
                .singleElement()
                .satisfies(row -> assertThat(row.payload()).containsEntry("word", "Allocate"));

        assertThat(new DocxImportParser().parse(new ByteArrayInputStream(docx()), ImportContentType.VOCABULARY))
                .singleElement()
                .satisfies(row -> assertThat(row.payload()).containsEntry("word", "Allocate"));
    }

    private String txt() {
        return "word=Allocate;meaning=phan bo;pronunciation=/a/;example=Allocate time;exampleMeaning=Phan bo thoi gian;level=A2";
    }

    private byte[] xlsx() throws Exception {
        try (var workbook = WorkbookFactory.create(true); var output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Vocabulary");
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("word");
            header.createCell(1).setCellValue("meaning");
            var row = sheet.createRow(1);
            row.createCell(0).setCellValue("Allocate");
            row.createCell(1).setCellValue("phan bo");
            workbook.write(output);
            return output.toByteArray();
        }
    }

    private byte[] docx() throws Exception {
        try (var document = new XWPFDocument(); var output = new ByteArrayOutputStream()) {
            var table = document.createTable(2, 2);
            table.getRow(0).getCell(0).setText("word");
            table.getRow(0).getCell(1).setText("meaning");
            table.getRow(1).getCell(0).setText("Allocate");
            table.getRow(1).getCell(1).setText("phan bo");
            document.write(output);
            return output.toByteArray();
        }
    }
}
