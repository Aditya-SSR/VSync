//! Parsers find their columns by header text, so a column VTOP adds, removes or
//! reorders does not shift values into the wrong fields. Every page here is
//! synthetic (made-up names and numbers) but shaped like VTOP's.

use lib_vtop::api::vtop::parser::attendance_parser::{parse_attendance, parse_full_attendance};
use lib_vtop::api::vtop::parser::canary::{check_attendance, check_exam_schedule, check_marks};
use lib_vtop::api::vtop::parser::exam_schedule_parser::parse_schedule;
use lib_vtop::api::vtop::parser::marks_parser::parse_marks;
use lib_vtop::api::vtop::vtop_errors::VtopError;

const VIEW: &str = r#"<a onclick="javascript:callStudentAttendanceDetailDisplay('AP2026271','22BCE0000','AP2026271000123','ETH');">View</a>"#;

fn attendance_row(prefix: &str, between: &str) -> String {
    format!(
        r#"<tr>{prefix}<td>1</td><td>Program Core</td>
        <td> CSE1001 - Data Structures - Embedded Theory
        </td><td>AP2026271000123 - A1+TA1 - 119</td><td>Dr. Test Faculty</td>
        <td>28</td><td>31</td><td><span>90%</span></td>{between}<td>-</td><td>{VIEW}</td></tr>"#
    )
}

fn attendance_page(extra_header: &str, between_header: &str, row: &str) -> String {
    format!(
        r#"<table><thead><tr>{extra_header}<th>Sl.No.</th><th>Category</th><th>Course Detail</th>
        <th>Class Detail</th><th>Faculty Detail</th><th>Attended Classes</th><th>Total Classes</th>
        <th>Attendance Percentage</th>{between_header}<th>Debar Status</th><th>View</th></tr></thead>
        <tbody>{row}</tbody></table>"#
    )
}

fn assert_course(r: &lib_vtop::api::vtop::types::AttendanceRecord) {
    assert_eq!(r.course_code, "CSE1001");
    assert_eq!(r.course_name, "Data Structures");
    assert_eq!(r.course_type, "Embedded Theory");
    assert_eq!(r.class_number, "AP2026271000123");
    assert_eq!(r.course_slot, "A1+TA1");
    assert_eq!(r.faculty, "Dr. Test Faculty");
    assert_eq!(r.attended_classes, "28");
    assert_eq!(r.total_classes, "31");
    assert_eq!(r.attendance_percentage, "90");
    assert_eq!(r.course_id, "AP2026271000123");
    assert_eq!(r.course_type_code, "ETH");
}

#[test]
fn attendance_without_a_between_column() {
    let page = attendance_page("", "", &attendance_row("", ""));
    let rows = parse_attendance(page);
    assert_eq!(rows.len(), 1);
    assert_course(&rows[0]);
    assert_eq!(rows[0].debar_status, "-");
    assert_eq!(rows[0].attendance_between_percentage, "0");
}

#[test]
fn attendance_with_a_between_column() {
    let page = attendance_page("", "<th>Attendance Fat Cat</th>", &attendance_row("", "<td>5%</td>"));
    let rows = parse_attendance(page);
    assert_eq!(rows.len(), 1);
    assert_course(&rows[0]);
    assert_eq!(rows[0].attendance_between_percentage, "5");
    assert_eq!(rows[0].debar_status, "-");
}

/// The 2.1.0 bug: a new first column shifted everything by one.
#[test]
fn attendance_survives_a_new_first_column() {
    let page = attendance_page(
        "<th>Select</th>",
        "",
        &attendance_row(r#"<td><input type="checkbox"></td>"#, ""),
    );
    let rows = parse_attendance(page);
    assert_eq!(rows.len(), 1);
    assert_course(&rows[0]);
}

#[test]
fn attendance_header_cells_written_as_td_are_not_data() {
    let page = format!(
        r#"<table><tr class="tableHeader"><td>Sl.No.</td><td>Category</td><td>Course Detail</td>
        <td>Class Detail</td><td>Faculty Detail</td><td>Attended Classes</td><td>Total Classes</td>
        <td>Attendance Percentage</td><td>Debar Status</td><td>View</td></tr>{}</table>"#,
        attendance_row("", "")
    );
    let rows = parse_attendance(page);
    assert_eq!(rows.len(), 1, "the header row must not become a course");
    assert_course(&rows[0]);
}

/// Found on the live page: the header row is plain `<td>` cells with no class,
/// and it must neither become a course nor stop the headers being read.
#[test]
fn attendance_header_row_with_plain_td_cells_is_skipped_and_read() {
    let page = format!(
        r#"<table><tr><td>Sl.No.</td><td>Category</td><td>Course Detail</td><td>Class Detail</td>
        <td>Faculty Detail</td><td>Attended Classes</td><td>Total Classes</td>
        <td>Attendance Percentage</td><td>Debar Status</td><td>View</td></tr>{}</table>"#,
        attendance_row("", "")
    );
    let rows = parse_attendance(page);
    assert_eq!(rows.len(), 1, "the header row must not become a course");
    assert_course(&rows[0]);
}

#[test]
fn attendance_with_unrecognised_headers_uses_the_old_positions() {
    let row = attendance_row("", "");
    let page = format!("<table><tr><th>a</th><th>b</th></tr>{row}</table>");
    let rows = parse_attendance(page);
    assert_eq!(rows.len(), 1);
    assert_course(&rows[0]);
}

#[test]
fn full_attendance_reads_a_session_per_row() {
    let page = r#"<table id="StudentAttendanceDetailDataTable"><thead><tr><th>Sl.No.</th><th>Date</th>
        <th>Slot</th><th>Day / Time</th><th>Status</th><th>Remark</th></tr></thead><tbody>
        <tr><td>1</td><td>10-Aug-2026</td><td>A1</td><td>MON / 09:00</td><td>Present</td><td>-</td></tr>
        <tr><td>2</td><td>11-Aug-2026</td><td>A1</td><td>TUE / 09:00</td><td>Absent</td><td>Medical</td></tr>
        </tbody></table>"#;
    let rows = parse_full_attendance(page.to_string());
    assert_eq!(rows.len(), 2);
    assert_eq!(rows[1].status, "Absent");
    assert_eq!(rows[1].remark, "Medical");
}

// --- canary -----------------------------------------------------------------

#[test]
fn canary_accepts_a_healthy_page_and_rejects_a_shifted_one() {
    let healthy = attendance_page("", "", &attendance_row("", ""));
    let rows = parse_attendance(healthy.clone());
    assert!(check_attendance(&healthy, &rows).is_ok());

    // Page with rows but nothing the parser can read (a redesign).
    let redesigned = format!("<div>{VIEW}</div>");
    let none = parse_attendance(redesigned.clone());
    assert!(none.is_empty());
    assert!(matches!(
        check_attendance(&redesigned, &none),
        Err(VtopError::LayoutChanged(page)) if page == "attendance"
    ));
}

#[test]
fn layout_changed_error_has_a_stable_wire_name() {
    let e = VtopError::LayoutChanged("attendance".into());
    assert_eq!(e.error_type(), "LayoutChanged");
    assert!(e.message().contains("attendance"));
}

// --- marks ------------------------------------------------------------------

const MARKS_PAGE: &str = r#"<table class="customTable">
  <tr class="tableHeader">{HEAD}</tr>
  <tr class="tableContent">{COURSE}</tr>
  <tr class="tableContent"><td colspan="9">
    <table class="customTable-level1">
      <tr class="tableHeader-level1"><td>Sl.No.</td><td>Mark Title</td><td>Max. Mark</td><td>Weightage %</td><td>Status</td><td>Scored Mark</td><td>Weightage Mark</td><td>Remark</td></tr>
      <tr class="tableContent-level1"><td>1</td><td>CAT-1</td><td>50</td><td>15</td><td>Present</td><td>41</td><td>12.30</td><td></td></tr>
    </table></td></tr></table>"#;

fn marks_page(extra_head: &str, extra_cell: &str) -> String {
    MARKS_PAGE
        .replace(
            "{HEAD}",
            &format!("{extra_head}<td>Sl.No.</td><td>Class Nbr</td><td>Course Code</td><td>Course Title</td><td>Course Type</td><td>Course System</td><td>Faculty</td><td>Slot</td>"),
        )
        .replace(
            "{COURSE}",
            &format!("{extra_cell}<td>1</td><td>AP2026271000123</td><td>CSE2001</td><td>Data Structures</td><td>Embedded Theory</td><td>CBCS</td><td>Dr. Test Faculty</td><td>A1+TA1</td>"),
        )
}

#[test]
fn marks_in_the_usual_layout() {
    let marks = parse_marks(marks_page("", ""));
    assert_eq!(marks.len(), 1);
    assert_eq!(marks[0].course_code, "CSE2001");
    assert_eq!(marks[0].course_title, "Data Structures");
    assert_eq!(marks[0].faculty, "Dr. Test Faculty");
    assert_eq!(marks[0].slot, "A1+TA1");
    assert_eq!(marks[0].details[0].mark_title, "CAT-1");
    assert_eq!(marks[0].details[0].scored_mark, "41");
    assert_eq!(marks[0].details[0].weightage_mark, "12.30");
}

#[test]
fn marks_survive_a_new_first_column() {
    // The row's class is "tableContent" for the header too in some pages; the
    // important part is that a shifted column is still read by name.
    let marks = parse_marks(marks_page("<td>Select</td>", "<td><input type=\"checkbox\"></td>"));
    assert_eq!(marks.len(), 1);
    assert_eq!(marks[0].course_code, "CSE2001");
    assert_eq!(marks[0].slot, "A1+TA1");
    assert!(check_marks(&marks).is_ok());
}

// --- exam schedule ----------------------------------------------------------

const EXAM_HEAD: &str = r#"<tr class="tableHeader"><td>S.No.</td><td>Course Code</td><td>Course Title</td><td>Course Type</td><td>Class ID</td><td>Slot</td><td>Exam Date</td><td>Exam Session</td><td>Reporting Time</td><td>Exam Time</td><td>Venue</td><td>Seat Location</td><td>Seat No.</td></tr>"#;
const EXAM_ROW: &str = "<tr class=\"tableContent\"><td>1</td><td>CSE2001</td><td>Data Structures</td><td>ETH</td><td>AP2026271000123</td><td>A1+TA1</td><td>10-Aug-2026</td><td>FN</td><td>09:15 AM</td><td>09:30 AM - 11:00 AM</td><td>AB1-101</td><td>Row 2</td><td>14</td></tr>";

#[test]
fn exam_schedule_groups_subjects_under_their_exam() {
    let page = format!(
        r#"<table>{EXAM_HEAD}<tr><td colspan="13"></td></tr>
        <tr><td colspan="13">CAT1</td></tr>{EXAM_ROW}
        <tr><td colspan="13">FAT</td></tr>{EXAM_ROW}</table>"#
    );
    let exams = parse_schedule(page);
    assert_eq!(exams.len(), 2, "the blank spacer row is not an exam");
    assert_eq!(exams[0].exam_type, "CAT1");
    assert_eq!(exams[1].exam_type, "FAT");
    let s = &exams[0].subjects[0];
    assert_eq!(s.course_code, "CSE2001");
    assert_eq!(s.exam_date, "10-Aug-2026");
    assert_eq!(s.venue, "AB1-101");
    assert_eq!(s.seat_number, "14");
    assert!(check_exam_schedule(&exams).is_ok());
}

/// Used to index `exams[usize::MAX]` and abort the whole app.
#[test]
fn a_subject_row_before_any_exam_heading_does_not_panic() {
    let page = format!("<table>{EXAM_HEAD}{EXAM_ROW}</table>");
    let exams = parse_schedule(page);
    assert_eq!(exams.len(), 1);
    assert_eq!(exams[0].subjects.len(), 1);
}

#[test]
fn exam_schedule_survives_a_new_column() {
    let head = EXAM_HEAD.replace("<tr class=\"tableHeader\">", "<tr class=\"tableHeader\"><td>Select</td>");
    let row = EXAM_ROW.replace("<tr class=\"tableContent\">", "<tr class=\"tableContent\"><td></td>");
    let page = format!("<table>{head}<tr><td colspan=\"14\">CAT1</td></tr>{row}</table>");
    let exams = parse_schedule(page);
    assert_eq!(exams[0].subjects[0].course_code, "CSE2001");
    assert_eq!(exams[0].subjects[0].seat_number, "14");
}
