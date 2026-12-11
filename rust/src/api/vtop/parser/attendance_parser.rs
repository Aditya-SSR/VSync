use regex::Regex;
use std::sync::LazyLock;
/// Compiled once. The attendance tables are the largest pages the app parses,
/// and these were rebuilt per row rather than per page.
static ROWS: LazyLock<Selector> = LazyLock::new(|| Selector::parse("tr").unwrap());
static ATTENDANCE_ROWS: LazyLock<Selector> =
    LazyLock::new(|| Selector::parse("#StudentAttendanceDetailDataTable tbody tr").unwrap());
static CELL: LazyLock<Selector> = LazyLock::new(|| Selector::parse("td").unwrap());
static BUTTON: LazyLock<Selector> = LazyLock::new(|| Selector::parse("button").unwrap());

use scraper::{Html, Selector};

use super::super::types::*;
use super::table::{clean_at, find_layout, is_header_row, Column};

/// Compiled once; this runs for every refresh.
///
/// Pattern: callStudentAttendanceDetailDisplay('AP2025264','23BCEXXXX','AM_CSE1008_00200','TH')
static ONCLICK: LazyLock<Regex> = LazyLock::new(|| {
    Regex::new(r"callStudentAttendanceDetailDisplay\s*\(\s*'[^']*'\s*,\s*'[^']*'\s*,\s*'([^']*)'\s*,\s*'([^']*)'\s*\)")
        .expect("valid regex")
});

// Indexes into the `Layout` the columns below resolve to.
const COURSE: usize = 0;
const CLASS: usize = 1;
const FACULTY: usize = 2;
const ATTENDED: usize = 3;
const TOTAL: usize = 4;
const PERCENT: usize = 5;
const BETWEEN: usize = 6;
const DEBAR: usize = 7;

/// The attendance summary table's columns, found by header text. The fixed
/// positions are what the table had when this was written and are used only
/// when the headers cannot be recognised.
const COLUMNS: [Column; 8] = [
    Column::required(&["course detail", "course name", "course"], 2),
    Column::required(&["class detail", "course code", "class"], 3),
    Column::required(&["faculty detail", "faculty"], 4),
    Column::required(&["attended classes", "attended"], 5),
    Column::required(&["total classes", "total"], 6),
    Column::required(&["attendance percentage", "percentage"], 7),
    Column::optional(&["attendance fat cat", "attendance fall", "attendance between"], 8),
    Column::optional(&["debar status", "debar"], 8),
];

/// Parses the attendance summary page into one record per course.
///
/// Columns are located by their header text, so a column VTOP adds, removes or
/// reorders does not shift the values into the wrong fields. If the headers are
/// not recognised the old fixed positions are used.
pub fn parse_attendance(html: String) -> Vec<AttendanceRecord> {
    let document = Html::parse_document(&html);
    let layout = find_layout(&document, &COLUMNS);

    let mut courses: Vec<AttendanceRecord> = Vec::new();

    // The first row is always the header, even when VTOP writes it with plain
    // `<td>` cells and no `<th>` or class to give it away.
    for row in document.select(&ROWS).skip(1) {
        if is_header_row(&row) {
            continue;
        }
        let cells: Vec<_> = row.select(&CELL).collect();
        let wide_enough = if layout.from_headers {
            cells.len() >= layout.min_cells()
        } else {
            cells.len() > 9
        };
        if !wide_enough {
            continue;
        }

        // course_id and course_type come from the "view" button's onclick.
        let (course_id, course_type_code) = match ONCLICK.captures(&row.html()) {
            Some(caps) => (
                caps.get(1).map_or(String::new(), |m| m.as_str().to_string()),
                caps.get(2).map_or(String::new(), |m| m.as_str().to_string()),
            ),
            None => (String::new(), String::new()),
        };

        // "MAT1001 - Calculus for Engineers - Embedded Lab"
        let raw_course_name = layout.text(&cells, COURSE);
        let course_parts: Vec<&str> = raw_course_name.split(" - ").collect();
        let course_code = course_parts.first().unwrap_or(&"").to_string();
        let course_name = course_parts.get(1).unwrap_or(&"").to_string();
        let course_type = course_parts.last().unwrap_or(&"").to_string();

        // "AP2024258000131 - L27+L28+L39+L40 - 119"
        let raw_class = layout.text(&cells, CLASS);
        let class_parts: Vec<&str> = raw_class.split(" - ").collect();
        let class_number = class_parts.first().unwrap_or(&"").to_string();
        let course_slot = class_parts.get(1).unwrap_or(&"").to_string();

        let (between, debar) = if layout.from_headers {
            (
                layout.text(&cells, BETWEEN).replace('%', ""),
                layout.text(&cells, DEBAR),
            )
        } else if cells.len() > 11 {
            // Old fixed layout with the "between" column present.
            (clean_at(&cells, 8).replace('%', ""), clean_at(&cells, 9))
        } else {
            ("0".to_string(), clean_at(&cells, 8))
        };

        courses.push(AttendanceRecord {
            class_number,
            course_code,
            course_name,
            course_type,
            course_type_code,
            course_slot,
            faculty: layout.text(&cells, FACULTY),
            attended_classes: layout.text(&cells, ATTENDED),
            total_classes: layout.text(&cells, TOTAL),
            attendance_percentage: layout.text(&cells, PERCENT).replace('%', ""),
            attendance_between_percentage: if between.is_empty() { "0".to_string() } else { between },
            debar_status: debar,
            course_id,
        });
    }
    courses
}

const DETAIL_COLUMNS: [Column; 6] = [
    Column::required(&["sl no", "s no", "serial"], 0),
    Column::required(&["date"], 1),
    Column::required(&["slot"], 2),
    Column::required(&["day"], 3),
    Column::required(&["status"], 4),
    Column::required(&["remark"], 5),
];

/// Parses one course's session-by-session attendance.
pub fn parse_full_attendance(html: String) -> Vec<AttendanceDetailRecord> {
    let document = Html::parse_document(&html);
    let layout = find_layout(&document, &DETAIL_COLUMNS);

    let mut attendance_lists: Vec<AttendanceDetailRecord> = Vec::new();
    for row in document.select(&ATTENDANCE_ROWS) {
        let cells: Vec<_> = row.select(&CELL).collect();
        if cells.len() < 6 || cells.len() < layout.min_cells() {
            continue;
        }
        attendance_lists.push(AttendanceDetailRecord {
            serial: layout.text(&cells, 0),
            date: layout.text(&cells, 1),
            slot: layout.text(&cells, 2),
            day_time: layout.text(&cells, 3),
            status: layout.text(&cells, 4),
            remark: layout.text(&cells, 5),
        });
    }
    attendance_lists
}

/// Whether the attendance page offers the CAPSTONE/SDP attendance button.
///
/// Only students with a capstone or SDP registration are given the button, so
/// this is how we know whether `processSdpAttendance` is worth requesting.
/// VTOP's own UI never calls that endpoint for a student without a
/// registration, and neither should we.
///
/// # Examples
///
/// ```
/// use lib_vtop::api::vtop::parser::attendance_parser::has_capstone_attendance;
///
/// let with = r#"<button class="btn btn-primary">View CAPSTONE/SDP Attendance</button>"#;
/// let without = r#"<button class="btn btn-primary">Refresh</button>"#;
///
/// assert!(has_capstone_attendance(with));
/// assert!(!has_capstone_attendance(without));
/// ```
pub fn has_capstone_attendance(html: &str) -> bool {
    let document = Html::parse_document(html);


    document.select(&BUTTON).any(|button| {
        let label = button
            .text()
            .collect::<String>()
            .split_whitespace()
            .collect::<Vec<_>>()
            .join(" ");
        label == "View CAPSTONE/SDP Attendance"
    })
}
