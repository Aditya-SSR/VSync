use super::super::types::*;
use super::table::{find_layout, Column};
use scraper::{Html, Selector};
use std::sync::LazyLock;

static COURSE_ROWS: LazyLock<Selector> =
    LazyLock::new(|| Selector::parse("tr.tableContent").expect("valid selector"));
static CELLS: LazyLock<Selector> =
    LazyLock::new(|| Selector::parse("td").expect("valid selector"));
static DETAIL_ROWS: LazyLock<Selector> =
    LazyLock::new(|| Selector::parse("tr.tableContent-level1").expect("valid selector"));

/// The columns of the course table (outer) and of each course's marks table
/// (nested), found by header text with the old positions as the fallback.
const COURSE_COLUMNS: [Column; 6] = [
    Column::optional(&["sl no", "s no"], 0),
    Column::required(&["course code"], 2),
    Column::required(&["course title"], 3),
    Column::required(&["course type"], 4),
    Column::required(&["faculty"], 6),
    Column::required(&["slot"], 7),
];
const DETAIL_COLUMNS: [Column; 8] = [
    Column::optional(&["sl no", "s no"], 0),
    Column::required(&["mark title"], 1),
    Column::required(&["max mark", "max"], 2),
    Column::required(&["weightage"], 3),
    Column::required(&["status"], 4),
    Column::required(&["scored mark", "scored"], 5),
    Column::required(&["weightage mark"], 6),
    Column::optional(&["remark"], 7),
];

/// Parses the marks page.
///
/// The page is a table whose rows come in two kinds: a **course row** (serial
/// number, code, title, type, faculty, slot) and, after it, a **details row**
/// that holds a nested table of that course's individual marks. The two used to
/// be told apart purely by position (course, details, course, details...), so a
/// course with no details row shifted every row after it onto the wrong kind,
/// and a short row panicked on an out-of-range index. A row is now classified by
/// what it contains, and a missing cell reads as empty rather than aborting.
pub fn parse_marks(html: String) -> Vec<Marks> {
    let document = Html::parse_document(&html);
    let course_layout = find_layout(&document, &COURSE_COLUMNS);
    let detail_layout = find_layout(&document, &DETAIL_COLUMNS);
    let mut courses: Vec<Marks> = Vec::new();
    let mut current: Option<Marks> = None;

    for row in document.select(&COURSE_ROWS) {
        let detail_rows: Vec<_> = row.select(&DETAIL_ROWS).collect();

        if !detail_rows.is_empty() {
            // A details row belongs to the course row before it. One with no
            // course to belong to is not data.
            let Some(course) = current.as_mut() else {
                continue;
            };
            course.details = detail_rows
                .iter()
                .map(|detail| {
                    let cells: Vec<_> = detail.select(&CELLS).collect();
                    MarksRecordEach {
                        serial_number: detail_layout.text(&cells, 0),
                        mark_title: detail_layout.text(&cells, 1),
                        max_mark: detail_layout.text(&cells, 2),
                        weightage: detail_layout.text(&cells, 3),
                        status: detail_layout.text(&cells, 4),
                        scored_mark: detail_layout.text(&cells, 5),
                        weightage_mark: detail_layout.text(&cells, 6),
                        remark: detail_layout.text(&cells, 7),
                    }
                })
                .collect();
            continue;
        }

        let cells: Vec<_> = row.select(&CELLS).collect();
        // A course row has the code, title, type, faculty and slot columns; a
        // row narrower than that is a notice or a spacer, not a course.
        if cells.len() < course_layout.min_cells() {
            continue;
        }

        if let Some(done) = current.take() {
            courses.push(done);
        }
        current = Some(Marks {
            serial_number: course_layout.text(&cells, 0),
            course_code: course_layout.text(&cells, 1),
            course_title: course_layout.text(&cells, 2),
            course_type: course_layout.text(&cells, 3),
            faculty: course_layout.text(&cells, 4),
            slot: course_layout.text(&cells, 5),
            details: vec![],
        });
    }

    if let Some(done) = current {
        courses.push(done);
    }
    courses
}
