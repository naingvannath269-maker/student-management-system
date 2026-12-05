package com.sms.util;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.sms.model.Score;
import com.sms.model.Student;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.ArrayList;

/** Builds the "Academic Transcript" PDF (all terms, GPA per term and overall, grading scale). */
public final class TranscriptPdfExporter {

    private static final Color BLUE = new Color(0x1F, 0x4E, 0x8C);
    private static final Color LIGHT_BLUE = new Color(0xE3, 0xEC, 0xF8);
    private static final Color GRAY = new Color(0x55, 0x55, 0x55);

    private static final Font TITLE = new Font(Font.TIMES_ROMAN, 28, Font.BOLD, BLUE);
    private static final Font SUBTITLE = new Font(Font.TIMES_ROMAN, 12, Font.NORMAL, GRAY);
    private static final Font LABEL = new Font(Font.TIMES_ROMAN, 13, Font.BOLD, BLUE);
    private static final Font TEXT = new Font(Font.TIMES_ROMAN, 11, Font.NORMAL, Color.BLACK);
    private static final Font TEXT_BOLD = new Font(Font.TIMES_ROMAN, 11, Font.BOLD, Color.BLACK);
    private static final Font HEAD_WHITE = new Font(Font.TIMES_ROMAN, 12, Font.BOLD, Color.WHITE);
    private static final Font SMALL = new Font(Font.TIMES_ROMAN, 9, Font.ITALIC, GRAY);

    private TranscriptPdfExporter() { }

    public static void export(Student student, List<Score> scores, File file)
            throws IOException, DocumentException {

        Document document = new Document(PageSize.A4, 50, 50, 55, 55);
        try (FileOutputStream out = new FileOutputStream(file)) {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new BorderEvent());
            document.open();

            addHeader(document, student);

            // group scores by term: Year 1 / Semester 1, Year 1 / Semester 2, ...
            Map<Integer, List<Score>> byTerm = new TreeMap<>();
            for (Score s : scores) {
                byTerm.computeIfAbsent(s.getYear() * 10 + s.getSemester(), k -> new ArrayList<>()).add(s);
            }
            for (Map.Entry<Integer, List<Score>> term : byTerm.entrySet()) {
                int year = term.getKey() / 10;
                int semester = term.getKey() % 10;
                document.add(termTable(year, semester, term.getValue()));
            }

            document.add(overallTable(scores));
            document.add(legendTable());

            Paragraph printed = new Paragraph("Printed on " + LocalDate.now(), SMALL);
            printed.setAlignment(Element.ALIGN_RIGHT);
            printed.setSpacingBefore(12);
            document.add(printed);

            document.close();
        }
    }

    // ------------------------------------------------------------------ header

    private static void addHeader(Document document, Student student) throws DocumentException {
        Paragraph school = new Paragraph("STUDENT MANAGEMENT SYSTEM", SUBTITLE);
        school.setAlignment(Element.ALIGN_CENTER);
        document.add(school);

        Paragraph title = new Paragraph("Academic Transcript", TITLE);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(16);
        document.add(title);

        PdfPTable info = new PdfPTable(new float[] {3f, 2f});
        info.setWidthPercentage(100);
        info.addCell(plainCell("Name : " + safe(student.getFullName()), LABEL, Element.ALIGN_LEFT));
        info.addCell(plainCell("ID : " + safe(IdFormat.student(student.getStudentId())), LABEL, Element.ALIGN_RIGHT));
        info.addCell(plainCell("Major : " + safe(student.getMajorName()), TEXT, Element.ALIGN_LEFT));
        info.addCell(plainCell("Current term : Year " + student.getCurrentYear()
                + ", Semester " + student.getCurrentSemester(), TEXT, Element.ALIGN_RIGHT));
        info.setSpacingAfter(10);
        document.add(info);
    }

    // ------------------------------------------------------------------ tables

    private static PdfPTable termTable(int year, int semester, List<Score> scores) {
        PdfPTable table = new PdfPTable(new float[] {0.8f, 6f, 1.3f, 1.3f});
        table.setWidthPercentage(100);
        table.setSpacingBefore(10);
        table.setKeepTogether(true);

        // term title
        PdfPCell title = new PdfPCell(new Phrase("Year " + year + " - Semester " + semester, HEAD_WHITE));
        title.setColspan(4);
        title.setBackgroundColor(BLUE);
        title.setPadding(6);
        title.setBorderColor(BLUE);
        table.addCell(title);

        // column headings
        table.addCell(headCell("No.", Element.ALIGN_CENTER));
        table.addCell(headCell("Subjects", Element.ALIGN_LEFT));
        table.addCell(headCell("Credit", Element.ALIGN_CENTER));
        table.addCell(headCell("Grade", Element.ALIGN_CENTER));

        int no = 1;
        for (Score s : scores) {
            table.addCell(bodyCell(String.valueOf(no++), Element.ALIGN_CENTER, false));
            table.addCell(bodyCell(safe(s.getSubjectName()), Element.ALIGN_LEFT, false));
            table.addCell(bodyCell(String.valueOf(GradeScale.creditsOf(s)), Element.ALIGN_CENTER, false));
            table.addCell(bodyCell(safe(s.getLetterGrade()), Element.ALIGN_CENTER, false));
        }

        // term GPA row
        PdfPCell label = bodyCell("Term GPA", Element.ALIGN_RIGHT, true);
        label.setColspan(2);
        table.addCell(label);
        table.addCell(bodyCell(String.valueOf(GradeScale.totalCredits(scores)), Element.ALIGN_CENTER, true));
        table.addCell(bodyCell(String.format("%.2f", GradeScale.gpa(scores)), Element.ALIGN_CENTER, true));
        return table;
    }

    private static PdfPTable overallTable(List<Score> scores) {
        PdfPTable table = new PdfPTable(new float[] {7.1f, 1.3f, 1.3f});
        table.setWidthPercentage(100);
        table.setSpacingBefore(12);
        table.setKeepTogether(true);

        PdfPCell label = new PdfPCell(new Phrase("GPA (all terms)", HEAD_WHITE));
        label.setBackgroundColor(BLUE);
        label.setBorderColor(BLUE);
        label.setPadding(6);
        label.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(label);

        PdfPCell credits = new PdfPCell(new Phrase(String.valueOf(GradeScale.totalCredits(scores)), HEAD_WHITE));
        credits.setBackgroundColor(BLUE);
        credits.setBorderColor(BLUE);
        credits.setPadding(6);
        credits.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(credits);

        PdfPCell gpa = new PdfPCell(new Phrase(String.format("%.2f", GradeScale.gpa(scores)), HEAD_WHITE));
        gpa.setBackgroundColor(BLUE);
        gpa.setBorderColor(BLUE);
        gpa.setPadding(6);
        gpa.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(gpa);
        return table;
    }

    private static PdfPTable legendTable() {
        PdfPTable table = new PdfPTable(new float[] {1f, 2f, 2f});
        table.setWidthPercentage(60);
        table.setHorizontalAlignment(Element.ALIGN_LEFT);
        table.setSpacingBefore(18);
        table.setKeepTogether(true);

        PdfPCell title = new PdfPCell(new Phrase("Grading Scale", LABEL));
        title.setColspan(3);
        title.setBorder(Rectangle.NO_BORDER);
        title.setPaddingBottom(4);
        table.addCell(title);

        table.addCell(headCell("Grade", Element.ALIGN_CENTER));
        table.addCell(headCell("Score", Element.ALIGN_CENTER));
        table.addCell(headCell("Remark", Element.ALIGN_LEFT));
        for (String[] row : GradeScale.legend()) {
            table.addCell(bodyCell(row[0], Element.ALIGN_CENTER, false));
            table.addCell(bodyCell(row[1], Element.ALIGN_CENTER, false));
            table.addCell(bodyCell(row[2], Element.ALIGN_LEFT, false));
        }
        return table;
    }

    // ------------------------------------------------------------------ cells

    private static PdfPCell plainCell(String text, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(align);
        cell.setPaddingBottom(4);
        return cell;
    }

    private static PdfPCell headCell(String text, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, LABEL));
        cell.setBackgroundColor(LIGHT_BLUE);
        cell.setBorderColor(BLUE);
        cell.setHorizontalAlignment(align);
        cell.setPadding(5);
        return cell;
    }

    private static PdfPCell bodyCell(String text, int align, boolean bold) {
        PdfPCell cell = new PdfPCell(new Phrase(text, bold ? TEXT_BOLD : TEXT));
        cell.setBorderColor(BLUE);
        cell.setHorizontalAlignment(align);
        cell.setPadding(5);
        if (bold) {
            cell.setBackgroundColor(LIGHT_BLUE);
        }
        return cell;
    }

    private static String safe(String value) {
        return value == null ? "-" : value;
    }

    // ------------------------------------------------------------------ page border

    /** Draws the double blue frame on every page (like the sample transcript). */
    private static class BorderEvent extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            Rectangle page = document.getPageSize();
            canvas.saveState();
            canvas.setColorStroke(BLUE);
            canvas.setLineWidth(2.2f);
            canvas.rectangle(22, 22, page.getWidth() - 44, page.getHeight() - 44);
            canvas.stroke();
            canvas.setLineWidth(0.7f);
            canvas.rectangle(28, 28, page.getWidth() - 56, page.getHeight() - 56);
            canvas.stroke();
            canvas.restoreState();
        }
    }
}
