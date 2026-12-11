//! Layout-change detection ("the canary").
//!
//! A parser never fails: given a page it does not understand it returns rows
//! with empty fields, or no rows at all, and the app then shows "N/A" as if
//! that were the student's data. These checks look at what a parser produced
//! and recognise the signature of a redesign: rows that exist but whose key
//! fields are empty, or a page that plainly holds data rows and yielded none.
//!
//! When one trips, the client returns [`VtopError::LayoutChanged`] instead of
//! the broken records, so the app keeps the last good copy and tells the student
//! what actually happened.
//!
//! The rule is deliberately lenient: it trips only when **at least half** the
//! rows are unreadable, so one odd row (a course with no faculty, say) never
//! raises a false alarm.

use super::super::types::*;
use super::super::vtop_errors::VtopError;

fn layout_changed(page: &str) -> VtopError {
    VtopError::LayoutChanged(page.to_string())
}

fn is_number(text: &str) -> bool {
    text.trim().trim_end_matches('%').trim().parse::<f64>().is_ok()
}

/// `true` when fewer than half of `total` rows are healthy.
fn mostly_broken(total: usize, healthy: usize) -> bool {
    total > 0 && healthy * 2 < total
}

/// Attendance: every row should have a course code and numeric class counts.
///
/// An empty result is also suspect when the page still contains the "view
/// attendance detail" buttons that every course row carries.
pub fn check_attendance(html: &str, records: &[AttendanceRecord]) -> Result<(), VtopError> {
    if records.is_empty() {
        return if html.contains("AttendanceDetail") {
            Err(layout_changed("attendance"))
        } else {
            Ok(())
        };
    }
    let healthy = records
        .iter()
        .filter(|r| {
            !r.course_code.is_empty()
                && is_number(&r.total_classes)
                && is_number(&r.attended_classes)
                && is_number(&r.attendance_percentage)
        })
        .count();
    if mostly_broken(records.len(), healthy) {
        Err(layout_changed("attendance"))
    } else {
        Ok(())
    }
}

/// Timetable: every class and every registered course needs a code and a name.
/// This is the check that would have caught the "N/A" course names of 2.1.0.
pub fn check_timetable(timetable: &Timetable) -> Result<(), VtopError> {
    let classes = [
        &timetable.monday,
        &timetable.tuesday,
        &timetable.wednesday,
        &timetable.thursday,
        &timetable.friday,
        &timetable.saturday,
        &timetable.sunday,
    ]
    .into_iter()
    .flatten()
    .collect::<Vec<_>>();

    let healthy_classes = classes
        .iter()
        .filter(|c| !c.course_code.is_empty() && !c.course_name.is_empty())
        .count();
    let healthy_courses = timetable
        .courses
        .iter()
        .filter(|c| !c.course_code.is_empty() && !c.course_name.is_empty())
        .count();

    if mostly_broken(classes.len(), healthy_classes)
        || mostly_broken(timetable.courses.len(), healthy_courses)
    {
        Err(layout_changed("timetable"))
    } else {
        Ok(())
    }
}

/// Marks: a course row without a code or title is a shifted column.
pub fn check_marks(courses: &[Marks]) -> Result<(), VtopError> {
    let healthy = courses
        .iter()
        .filter(|c| !c.course_code.is_empty() && !c.course_title.is_empty())
        .count();
    if mostly_broken(courses.len(), healthy) {
        Err(layout_changed("marks"))
    } else {
        Ok(())
    }
}

/// Exam schedule: each subject needs a course code and a date.
pub fn check_exam_schedule(groups: &[PerExamScheduleRecord]) -> Result<(), VtopError> {
    let subjects: Vec<_> = groups.iter().flat_map(|g| g.subjects.iter()).collect();
    let healthy = subjects
        .iter()
        .filter(|s| !s.course_code.is_empty() && !s.exam_date.is_empty())
        .count();
    if mostly_broken(subjects.len(), healthy) {
        Err(layout_changed("exams"))
    } else {
        Ok(())
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn record(code: &str, attended: &str, total: &str, pct: &str) -> AttendanceRecord {
        AttendanceRecord {
            class_number: String::new(),
            course_code: code.into(),
            course_name: String::new(),
            course_type: String::new(),
            course_type_code: String::new(),
            course_slot: String::new(),
            faculty: String::new(),
            attended_classes: attended.into(),
            total_classes: total.into(),
            attendance_percentage: pct.into(),
            attendance_between_percentage: "0".into(),
            debar_status: String::new(),
            course_id: String::new(),
        }
    }

    #[test]
    fn healthy_attendance_passes() {
        let rows = vec![record("CSE1001", "28", "31", "90"), record("MAT1001", "9", "10", "90")];
        assert!(check_attendance("", &rows).is_ok());
    }

    #[test]
    fn shifted_columns_trip_the_canary() {
        // Faculty text landed where the counts belong.
        let rows = vec![record("CSE1001", "Dr. X", "Dr. X", "N/A"), record("MAT1001", "", "", "")];
        assert!(matches!(check_attendance("", &rows), Err(VtopError::LayoutChanged(p)) if p == "attendance"));
    }

    #[test]
    fn one_odd_row_is_tolerated() {
        let rows = vec![
            record("CSE1001", "28", "31", "90"),
            record("MAT1001", "9", "10", "90"),
            record("", "", "", ""),
        ];
        assert!(check_attendance("", &rows).is_ok());
    }

    #[test]
    fn data_buttons_with_no_records_trip_it_but_a_blank_page_does_not() {
        let with_buttons = "<a onclick=\"processViewAttendanceDetail('a','b','c','TH')\">View</a>";
        assert!(check_attendance(with_buttons, &[]).is_err());
        assert!(check_attendance("<p>No records found</p>", &[]).is_ok());
    }

    #[test]
    fn timetable_with_empty_names_trips_it() {
        let class = |name: &str| TimetableClass {
            start_time: "09:00".into(),
            end_time: "09:50".into(),
            course_name: name.into(),
            slot: "A1".into(),
            venue: "AB1-101".into(),
            faculty: String::new(),
            course_code: "CSE1001".into(),
            course_type: "ETH".into(),
            credits: String::new(),
        };
        let mut tt = Timetable {
            monday: vec![class("Data Structures")],
            tuesday: vec![],
            wednesday: vec![],
            thursday: vec![],
            friday: vec![],
            saturday: vec![],
            sunday: vec![],
            courses: vec![],
        };
        assert!(check_timetable(&tt).is_ok());
        tt.monday = vec![class(""), class("")];
        assert!(check_timetable(&tt).is_err());
    }

    #[test]
    fn empty_results_are_not_an_alarm_for_marks_and_exams() {
        assert!(check_marks(&[]).is_ok());
        assert!(check_exam_schedule(&[]).is_ok());
    }
}
