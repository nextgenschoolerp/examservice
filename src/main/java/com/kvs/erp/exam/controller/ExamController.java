package com.kvs.erp.exam.controller;

import com.kvs.erp.exam.config.ExamPerms;
import com.kvs.core.dto.ApiResponse;
import com.kvs.core.exception.BadRequestException;
import com.kvs.erp.exam.dto.*;
import com.kvs.erp.exam.service.AdmitCardService;
import com.kvs.erp.exam.service.ExamResultService;
import com.kvs.erp.exam.service.ExamSetupService;
import com.kvs.erp.exam.service.MarkEntryService;
import com.kvs.erp.exam.service.ReportCardService;
import com.kvs.erp.exam.service.SeatingService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Module 05 assessments (examservice). Students, classes and sections are read from the studentservice tables.
 * Covers user stories:
 * - US-05000: Configure assessment terms, subject weightage ratios, and grading scales
 * - US-05003: Enter student scholastic scores via responsive web mark entry grids
 * - US-05005: Lock examination score entry screens automatically upon timer expiration (T_lock)
 * - US-05006: Submit formal ticket requests to unlock locked mark sheets for correction
 * - US-05007: Compile master broadsheets aggregating formative and summative assessments
 * - US-05008: Evaluate co-scholastic rubrics covering sports, arts, and value education
 * - US-05009: Synthesize multi-dimensional data into NEP 2020-compliant holistic progress cards
 * - US-05010: Publish digital report cards directly to parent mobile application portals
 * - US-05011: Generate class rank lists, subject topper reports, and percentile bands
 * - US-05013: Track term-on-term academic progress trends using comparative bar charts
 * - US-05016: Flag incomplete grade entries before initiating final report card compilation
 * - US-05018: Attach custom teacher narrative remarks to individual student progress cards
 */
@RestController
@Slf4j
@RequestMapping("/api/v1/exams")
public class ExamController {

    @Autowired private ExamSetupService setupService;
    @Autowired private MarkEntryService markEntryService;
    @Autowired private ExamResultService resultService;
    @Autowired private AdmitCardService admitCardService;
    @Autowired private ReportCardService reportCardService;
    @Autowired private SeatingService seatingService;

    // ------------------------------------------------------------------ US-05000 setup

    @PostMapping("/grading-scales")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<GradingScaleResponse>> createScale(@Valid @RequestBody CreateGradingScaleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Grading scale created", setupService.createScale(request)));
    }

    @PutMapping("/terms/{examTermId}/template")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<ExamTermResponse>> linkTemplate(@PathVariable("examTermId") java.util.UUID examTermId,
                                                                      @RequestBody com.kvs.erp.exam.dto.LinkTemplateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Template linked", setupService.linkTemplate(examTermId, request.getTemplateId())));
    }

    @PutMapping("/grading-scales/{gradingScaleId}")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<GradingScaleResponse>> updateScale(@PathVariable("gradingScaleId") java.util.UUID gradingScaleId,
                                                                         @Valid @RequestBody CreateGradingScaleRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Grading scale saved", setupService.updateScale(gradingScaleId, request)));
    }

    @GetMapping("/grading-scales")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<ApiResponse<List<GradingScaleResponse>>> listScales(@RequestParam(value = "tenantId", required = false) String tenantId) {
        return ResponseEntity.ok(ApiResponse.success(setupService.listScales(tenantId)));
    }

    @PostMapping("/terms")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<ExamTermResponse>> createTerm(@Valid @RequestBody CreateExamTermRequest request) {
        log.info("Request to create exam term {}", request.getTermName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Exam term created", setupService.createTerm(request)));
    }

    /** Changes the dates of an existing term (start, end, T_lock) */
    @PutMapping("/terms/{examTermId}/dates")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<ExamTermResponse>> updateTermDates(@PathVariable("examTermId") UUID examTermId,
                                                                         @Valid @RequestBody UpdateExamTermDatesRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Exam term dates saved", setupService.updateTermDates(examTermId, request)));
    }

    @GetMapping("/terms")
    @PreAuthorize(ExamPerms.STUDENTS_VIEW)
    public ResponseEntity<ApiResponse<List<ExamTermResponse>>> listTerms(
            @RequestParam(value = "tenantId", required = false) String tenantId,
            @RequestParam(value = "academicYearId", required = false) UUID academicYearId) {
        return ResponseEntity.ok(ApiResponse.success(setupService.listTerms(tenantId, academicYearId)));
    }

    @GetMapping("/terms/{examTermId}")
    @PreAuthorize(ExamPerms.STUDENTS_VIEW)
    public ResponseEntity<ApiResponse<ExamTermResponse>> getTerm(@PathVariable("examTermId") UUID examTermId) {
        return ResponseEntity.ok(ApiResponse.success(setupService.getTerm(examTermId)));
    }

    @PostMapping("/terms/{examTermId}/subjects")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<List<ExamSubjectResponse>>> addSubjects(@PathVariable("examTermId") UUID examTermId,
                                                                              @Valid @RequestBody AddExamSubjectsRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Subjects configured", setupService.addSubjects(examTermId, request)));
    }

    @GetMapping("/terms/{examTermId}/subjects")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<ApiResponse<List<ExamSubjectResponse>>> listSubjects(@PathVariable("examTermId") UUID examTermId,
                                                                               @RequestParam(value = "gradeId", required = false) UUID gradeId) {
        return ResponseEntity.ok(ApiResponse.success(setupService.listSubjects(examTermId, gradeId)));
    }

    /** Date sheet: the date and time of each paper of one class (printed on admit cards) */
    @PutMapping("/terms/{examTermId}/date-sheet")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<List<ExamSubjectResponse>>> saveDateSheet(@PathVariable("examTermId") UUID examTermId,
                                                                                @Valid @RequestBody SaveDateSheetRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Date sheet saved", setupService.saveDateSheet(examTermId, request)));
    }

    /** Seating of a class for an exam: its room and each student's seat (the roll number unless set by hand) */
    @GetMapping("/terms/{examTermId}/seating")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<ApiResponse<SeatingResponse>> seating(@PathVariable("examTermId") UUID examTermId,
                                                                @RequestParam(value = "sectionId", required = false) UUID sectionId,
                                                                @RequestParam(value = "branchId", required = false) String branchId) {
        return ResponseEntity.ok(ApiResponse.success(seatingService.seating(examTermId, require(sectionId, "sectionId"), branchId)));
    }

    /** The room where a class sits an exam; a blank room clears it */
    @PutMapping("/terms/{examTermId}/sections/{sectionId}/room")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<String>> saveRoom(@PathVariable("examTermId") UUID examTermId,
                                                        @PathVariable("sectionId") UUID sectionId,
                                                        @RequestBody SaveRoomRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Room saved", seatingService.saveRoom(examTermId, sectionId, request.room())));
    }

    /** Seats set by hand for students of an exam; a blank seat takes the student back to the roll number */
    @PutMapping("/terms/{examTermId}/seats")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<String>> saveSeats(@PathVariable("examTermId") UUID examTermId,
                                                         @RequestBody SaveSeatingRequest request) {
        seatingService.saveSeats(examTermId, request);
        return ResponseEntity.ok(ApiResponse.success("Seats saved", "Seats saved"));
    }

    /** Admit cards of a section, one page per student; students on hold are left out and counted in X-Admit-Cards-Withheld */
    @GetMapping("/terms/{examTermId}/admit-cards")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<byte[]> admitCards(@PathVariable("examTermId") UUID examTermId,
                                             @RequestParam(value = "sectionId", required = false) UUID sectionId,
                                             @RequestParam(value = "branchId", required = false) String branchId) {
        return pdf(admitCardService.forSection(examTermId, require(sectionId, "sectionId"), branchId));
    }

    /** One student's admit card (staff, and a parent for their own child); 409 when the student is on hold */
    @GetMapping("/students/{studentId}/admit-card")
    @PreAuthorize(ExamPerms.STUDENTS_VIEW)
    public ResponseEntity<byte[]> admitCard(@PathVariable("studentId") UUID studentId,
                                            @RequestParam(value = "examTermId", required = false) UUID examTermId) {
        return pdf(admitCardService.forStudent(require(examTermId, "examTermId"), studentId));
    }

    /** A student's date sheet for a term (staff, and a parent for their own child: the parent app's hall ticket) */
    @GetMapping("/students/{studentId}/date-sheet")
    @PreAuthorize(ExamPerms.STUDENTS_VIEW)
    public ResponseEntity<ApiResponse<StudentDateSheetResponse>> studentDateSheet(@PathVariable("studentId") UUID studentId,
                                                                                  @RequestParam(value = "examTermId", required = false) UUID examTermId) {
        return ResponseEntity.ok(ApiResponse.success(admitCardService.dateSheetFor(require(examTermId, "examTermId"), studentId)));
    }

    /** Report cards of a section as one PDF, each student on a new page; DRAFT watermark until published */
    @GetMapping("/terms/{examTermId}/report-cards")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<byte[]> reportCards(@PathVariable("examTermId") UUID examTermId,
                                              @RequestParam(value = "sectionId", required = false) UUID sectionId,
                                              @RequestParam(value = "branchId", required = false) String branchId) {
        ReportCardService.ReportCards cards = reportCardService.forSection(examTermId, require(sectionId, "sectionId"), branchId);
        return pdf(cards.pdf(), cards.filename(), "X-Report-Cards", cards.cards());
    }

    /** One student's report card as a PDF (the progress card's access: a parent only once it is published) */
    @GetMapping("/students/{studentId}/progress-card/pdf")
    @PreAuthorize(ExamPerms.STUDENTS_VIEW)
    public ResponseEntity<byte[]> reportCard(@PathVariable("studentId") UUID studentId,
                                             @RequestParam(value = "examTermId", required = false) UUID examTermId) {
        ReportCardService.ReportCards card = reportCardService.forStudent(require(examTermId, "examTermId"), studentId);
        return pdf(card.pdf(), card.filename(), "X-Report-Cards", card.cards());
    }

    private static ResponseEntity<byte[]> pdf(byte[] body, String filename, String countHeader, int count) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .header(countHeader, String.valueOf(count))
                .header(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition, " + countHeader)
                .body(body);
    }

    private static ResponseEntity<byte[]> pdf(AdmitCardService.AdmitCards cards) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(cards.filename()).build().toString())
                .header("X-Admit-Cards", String.valueOf(cards.cards()))
                .header("X-Admit-Cards-Withheld", String.valueOf(cards.withheld()))
                .header(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition, X-Admit-Cards, X-Admit-Cards-Withheld")
                .body(cards.pdf());
    }

    /** US-05005: lock mark entry now */
    @PostMapping("/terms/{examTermId}/lock")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<ExamTermResponse>> lockTerm(@PathVariable("examTermId") UUID examTermId) {
        return ResponseEntity.ok(ApiResponse.success("Mark entry locked", setupService.lockTerm(examTermId)));
    }

    // ------------------------------------------------------------------ US-05003 / US-05006 / US-05016

    @GetMapping("/terms/{examTermId}/marks")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<ApiResponse<MarkSheetResponse>> markSheet(@PathVariable("examTermId") UUID examTermId,
                                                                    @RequestParam(value = "sectionId", required = false) UUID sectionId,
                                                                    @RequestParam(value = "subjectCode", required = false) String subjectCode,
                                                                    @RequestParam(value = "branchId", required = false) String branchId) {
        return ResponseEntity.ok(ApiResponse.success(markEntryService.markSheet(examTermId, require(sectionId, "sectionId"), require(subjectCode, "subjectCode"), branchId)));
    }

    @PutMapping("/terms/{examTermId}/marks")
    @PreAuthorize(ExamPerms.TERMS_MANAGE)
    public ResponseEntity<ApiResponse<MarkSheetResponse>> saveMarks(@PathVariable("examTermId") UUID examTermId,
                                                                    @RequestParam(value = "branchId", required = false) String branchId,
                                                                    @Valid @RequestBody SaveMarksRequest request) {
        log.info("Marks for term {} section {} subject {}", examTermId, request.getSectionId(), request.getSubjectCode());
        return ResponseEntity.ok(ApiResponse.success("Marks saved", markEntryService.saveMarks(examTermId, request, branchId)));
    }

    /** Moderation trail: every entry and correction of marks in a term, with who, when, old and new value */
    @GetMapping("/terms/{examTermId}/mark-changes")
    @PreAuthorize(ExamPerms.TERMS_2_VIEW)
    public ResponseEntity<ApiResponse<com.kvs.erp.exam.dto.MarkChangePage>> markChanges(
            @PathVariable("examTermId") UUID examTermId,
            @RequestParam(value = "gradeId", required = false) UUID gradeId,
            @RequestParam(value = "sectionId", required = false) UUID sectionId,
            @RequestParam(value = "subjectCode", required = false) String subjectCode,
            @RequestParam(value = "correctionsOnly", required = false, defaultValue = "false") boolean correctionsOnly,
            @RequestParam(value = "afterLockOnly", required = false, defaultValue = "false") boolean afterLockOnly,
            @RequestParam(value = "page", required = false, defaultValue = "0") int page,
            @RequestParam(value = "size", required = false, defaultValue = "10") int size,
            @RequestParam(value = "order", required = false, defaultValue = "desc") String order) {
        return ResponseEntity.ok(ApiResponse.success(markEntryService.changeHistory(examTermId, gradeId, sectionId, subjectCode,
                correctionsOnly, afterLockOnly, page, size, order)));
    }

    @PostMapping("/terms/{examTermId}/unlock-tickets")
    @PreAuthorize(ExamPerms.TERMS_3_MANAGE)
    public ResponseEntity<ApiResponse<UnlockTicketResponse>> requestUnlock(@PathVariable("examTermId") UUID examTermId,
                                                                           @Valid @RequestBody UnlockTicketRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Unlock ticket raised", markEntryService.requestUnlock(examTermId, request)));
    }

    @GetMapping("/terms/{examTermId}/unlock-tickets")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<ApiResponse<List<UnlockTicketResponse>>> listTickets(@PathVariable("examTermId") UUID examTermId) {
        return ResponseEntity.ok(ApiResponse.success(markEntryService.listTickets(examTermId)));
    }

    @PatchMapping("/unlock-tickets/{ticketId}/decision")
    @PreAuthorize(ExamPerms.TEMPLATES_MANAGE)
    public ResponseEntity<ApiResponse<UnlockTicketResponse>> decide(@PathVariable("ticketId") UUID ticketId,
                                                                    @Valid @RequestBody UnlockDecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Unlock ticket " + request.getDecision().name().toLowerCase(), markEntryService.decide(ticketId, request)));
    }

    @GetMapping("/terms/{examTermId}/completeness")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<ApiResponse<MarkCompletenessResponse>> completeness(@PathVariable("examTermId") UUID examTermId,
                                                                              @RequestParam(value = "sectionId", required = false) UUID sectionId,
                                                                              @RequestParam(value = "gradeId", required = false) UUID gradeId,
                                                                              @RequestParam(value = "branchId", required = false) String branchId) {
        return ResponseEntity.ok(ApiResponse.success(markEntryService.completeness(examTermId, sectionId, gradeId, branchId)));
    }

    // ------------------------------------------------------------------ results

    @GetMapping("/terms/{examTermId}/broadsheet")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<ApiResponse<BroadsheetResponse>> broadsheet(@PathVariable("examTermId") UUID examTermId,
                                                                      @RequestParam(value = "sectionId", required = false) UUID sectionId,
                                                                      @RequestParam(value = "branchId", required = false) String branchId) {
        return ResponseEntity.ok(ApiResponse.success(resultService.broadsheet(examTermId, require(sectionId, "sectionId"), branchId)));
    }

    /** School-wide results of a term: the broadsheet of every section with students (Academics outlook; leadership only). */
    @GetMapping("/terms/{examTermId}/school-results")
    @PreAuthorize(ExamPerms.TERMS_3_VIEW)
    public ResponseEntity<ApiResponse<List<BroadsheetResponse>>> schoolResults(@PathVariable("examTermId") UUID examTermId,
                                                                               @RequestParam(value = "branchId", required = false) String branchId) {
        return ResponseEntity.ok(ApiResponse.success(resultService.schoolBroadsheets(examTermId, branchId)));
    }

    @GetMapping("/terms/{examTermId}/rank-list")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<ApiResponse<RankListResponse>> rankList(@PathVariable("examTermId") UUID examTermId,
                                                                  @RequestParam(value = "gradeId", required = false) UUID gradeId,
                                                                  @RequestParam(value = "sectionId", required = false) UUID sectionId,
                                                                  @RequestParam(value = "branchId", required = false) String branchId) {
        return ResponseEntity.ok(ApiResponse.success(resultService.rankList(examTermId, gradeId, sectionId, branchId)));
    }

    @PutMapping("/terms/{examTermId}/co-scholastic")
    @PreAuthorize(ExamPerms.TERMS_MANAGE)
    public ResponseEntity<ApiResponse<CoScholasticResponse>> saveCoScholastic(@PathVariable("examTermId") UUID examTermId,
                                                                              @Valid @RequestBody SaveCoScholasticRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Co-scholastic grades saved", resultService.saveCoScholastic(examTermId, request)));
    }

    @GetMapping("/terms/{examTermId}/co-scholastic")
    @PreAuthorize(ExamPerms.TERMS_VIEW)
    public ResponseEntity<ApiResponse<CoScholasticResponse>> coScholastic(@PathVariable("examTermId") UUID examTermId,
                                                                          @RequestParam(value = "sectionId", required = false) UUID sectionId,
                                                                          @RequestParam(value = "branchId", required = false) String branchId) {
        return ResponseEntity.ok(ApiResponse.success(resultService.coScholastic(examTermId, require(sectionId, "sectionId"), branchId)));
    }

    @PostMapping("/terms/{examTermId}/publish")
    @PreAuthorize(ExamPerms.TERMS_2_MANAGE)
    public ResponseEntity<ApiResponse<PublishResultsResponse>> publish(@PathVariable("examTermId") UUID examTermId,
                                                                       @RequestParam(value = "branchId", required = false) String branchId,
                                                                       @Valid @RequestBody PublishResultsRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Progress cards published", resultService.publish(examTermId, request.getSectionId(), branchId)));
    }

    @GetMapping("/students/{studentId}/progress-card")
    @PreAuthorize(ExamPerms.STUDENTS_VIEW)
    public ResponseEntity<ApiResponse<ProgressCardResponse>> progressCard(@PathVariable("studentId") UUID studentId,
                                                                          @RequestParam(value = "examTermId", required = false) UUID examTermId) {
        return ResponseEntity.ok(ApiResponse.success(resultService.progressCard(studentId, require(examTermId, "examTermId"))));
    }

    @PutMapping("/students/{studentId}/progress-card/remarks")
    @PreAuthorize(ExamPerms.STUDENTS_MANAGE)
    public ResponseEntity<ApiResponse<ProgressCardResponse>> saveRemarks(@PathVariable("studentId") UUID studentId,
                                                                         @Valid @RequestBody ProgressRemarksRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Remarks saved", resultService.saveRemarks(studentId, request)));
    }

    @GetMapping("/students/{studentId}/progress-trend")
    @PreAuthorize(ExamPerms.STUDENTS_VIEW)
    public ResponseEntity<ApiResponse<ProgressTrendResponse>> progressTrend(@PathVariable("studentId") UUID studentId) {
        return ResponseEntity.ok(ApiResponse.success(resultService.progressTrend(studentId)));
    }

    /** A missing query parameter answers 400 (not the generic 500 of MissingServletRequestParameterException). */
    private static <T> T require(T value, String name) {
        if (value == null || (value instanceof String text && text.isBlank())) {
            throw new BadRequestException(name + " is required");
        }
        return value;
    }
}
