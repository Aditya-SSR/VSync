use super::super::types::*;
use super::table::{clean, find_layout, is_header_row, Column};
use scraper::{Html, Selector};
use std::sync::LazyLock;

static ROWS: LazyLock<Selector> = LazyLock::new(|| Selector::parse("tr").expect("valid selector"));
static CELLS: LazyLock<Selector> = LazyLock::new(|| Selector::parse("td").expect("valid selector"));

/// The exam table's columns, found by header text with the old positions as
/// the fallback. All thirteen are needed for a row to count as a subject.
const COLUMNS: [Column; 13] = [
    Column::optional(&["s no", "sl no", "serial"], 0),
    Column::required(&["course code"], 1),
    Column::required(&["course title", "course name"], 2),
    Column::required(&["course type"], 3),
    Column::required(&["class id", "class nbr", "class number"], 4),
    Column::required(&["slot"], 5),
    Column::required(&["exam date"], 6),
    Column::required(&["exam session", "session"], 7),
    Column::required(&["reporting time"], 8),
    Column::required(&["exam time"], 9),
    Column::required(&["venue"], 10),
    Column::required(&["seat location"], 11),
    Column::required(&["seat no", "seat number"], 12),
];

/// Parses the exam schedule: a heading row per exam (CAT 1, FAT, ...) followed
/// by one row per subject.
///
/// Columns are located by header text. A subject row that appears before any
/// exam heading is kept under an unnamed exam rather than aborting the parse.
pub fn parse_schedule(html: String) -> Vec<PerExamScheduleRecord> {
    let document = Html::parse_document(&html);
    let layout = find_layout(&document, &COLUMNS);
    let mut exams: Vec<PerExamScheduleRecord> = Vec::new();

    // Without recognisable headers the first two rows are the title and the
    // header, as they always were; with them, header rows are recognised
    // by their `<th>` cells or `tableHeader` class.
    let skip = if layout.from_headers { 0 } else { 2 };

    for row in document.select(&ROWS).skip(skip) {
        if is_header_row(&row) {
            continue;
        }
        let cells: Vec<_> = row.select(&CELLS).collect();
        if cells.is_empty() {
            // A spacer row with no cells carries nothing.
            continue;
        }
        if cells.len() < 3 {
            let exam_type = clean(&cells[0]);
            // A blank spacer row between the header and the first exam.
            if exam_type.is_empty() {
                continue;
            }
            exams.push(PerExamScheduleRecord {
                exam_type,
                subjects: vec![],
            });
        } else if cells.len() >= layout.min_cells() && cells.len() > 3 {
            if exams.is_empty() {
                exams.push(PerExamScheduleRecord {
                    exam_type: String::new(),
                    subjects: vec![],
                });
            }
            let course = ExamScheduleRecord {
                serial_number: layout.text(&cells, 0),
                course_code: layout.text(&cells, 1),
                course_name: layout.text(&cells, 2),
                course_type: layout.text(&cells, 3),
                course_id: layout.text(&cells, 4),
                slot: layout.text(&cells, 5),
                exam_date: layout.text(&cells, 6),
                exam_session: layout.text(&cells, 7),
                reporting_time: layout.text(&cells, 8),
                exam_time: layout.text(&cells, 9),
                venue: layout.text(&cells, 10),
                seat_location: layout.text(&cells, 11),
                seat_number: layout.text(&cells, 12),
            };
            if let Some(group) = exams.last_mut() {
                group.subjects.push(course);
            }
        }
    }
    exams
}
