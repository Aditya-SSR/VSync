//! No parser may panic on a page it does not understand: a panic would take
//! the app down on a refresh instead of showing an error. Feeds every table
//! parser garbage, truncated pages and byte-level mutations of a real-shaped
//! page (a small deterministic fuzz, so a failure is reproducible).

use lib_vtop::api::vtop::parser::*;

const SEED_PAGE: &str = r#"<table><thead><tr><th>Sl.No.</th><th>Course Detail</th><th>Class Detail</th></tr></thead>
<tbody><tr class="tableContent"><td>1</td><td>CSE1001 - Data - Theory</td><td>AP1 - A1 - 1</td>
<td>x</td><td>y</td><td>1</td><td>2</td><td>3%</td><td>-</td><td>
<a onclick="callStudentAttendanceDetailDisplay('a','b','c','TH')">v</a></td></tr>
<tr class="tableContent"><td colspan="9"><table><tr class="tableContent-level1"><td>1</td></tr></table></td></tr>
</tbody></table>"#;

fn all_parsers(html: &str) {
    let h = || html.to_string();
    let _ = attendance_parser::parse_attendance(h());
    let _ = attendance_parser::parse_full_attendance(h());
    let _ = attendance_parser::has_capstone_attendance(html);
    let _ = marks_parser::parse_marks(h());
    let _ = exam_schedule_parser::parse_schedule(h());
    let _ = timetable_parser::parse_timetable(h());
    let _ = grade_view_parser::parse_grade_view(h());
    let _ = grade_history_parser::parse_grade_history(h());
    let _ = payment_receipts_parser::parse_payment_receipts(h());
    let _ = pending_payments_parser::parse_pending_payments(h());
    let _ = calendar_parser::parse_class_groups(h());
    let _ = calendar_parser::parse_calendar_months(h());
    let _ = profile_parser::parse_student_profile(h());
    let _ = digital_assignment_parser::parse_all_assignments(h());
}

#[test]
fn garbage_input_never_panics() {
    for page in ["", " ", "<", "<table", "</table></tr>", "\u{0}\u{1}", "<tr><td>", "<td colspan=\"x\">", "plain text"] {
        all_parsers(page);
    }
}

#[test]
fn truncated_pages_never_panic() {
    let bytes = SEED_PAGE.as_bytes();
    for end in (0..bytes.len()).step_by(3) {
        if let Ok(prefix) = std::str::from_utf8(&bytes[..end]) {
            all_parsers(prefix);
        }
    }
}

#[test]
fn mutated_pages_never_panic() {
    // A tiny xorshift so the run is the same every time.
    let mut state: u64 = 0x2545_F491_4F6C_DD1D;
    let mut next = || {
        state ^= state << 13;
        state ^= state >> 7;
        state ^= state << 17;
        state
    };
    let source: Vec<char> = SEED_PAGE.chars().collect();
    let noise = ['<', '>', '"', '\'', '&', '/', ' ', '\n', 'é', '0'];
    for _ in 0..300 {
        let mut page = source.clone();
        for _ in 0..(1 + next() % 6) {
            let at = (next() as usize) % page.len();
            match next() % 3 {
                0 => page[at] = noise[(next() as usize) % noise.len()],
                1 => {
                    page.remove(at);
                }
                _ => page.insert(at, noise[(next() as usize) % noise.len()]),
            }
        }
        all_parsers(&page.iter().collect::<String>());
    }
}
