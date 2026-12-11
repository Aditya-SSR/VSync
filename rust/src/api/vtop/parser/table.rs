//! Shared helpers for the table-based parsers.
//!
//! VTOP has twice inserted or reordered a column in a table the app reads by
//! position, and every value after it silently landed in the wrong field (the
//! "N/A everywhere" bug). The helpers here let a parser find its columns by the
//! **header text** instead, and fall back to the old fixed positions only when
//! the headers cannot be recognised.

use scraper::{ElementRef, Html, Selector};
use std::sync::LazyLock;

static TABLE: LazyLock<Selector> =
    LazyLock::new(|| Selector::parse("table").expect("valid selector"));
static ROW: LazyLock<Selector> = LazyLock::new(|| Selector::parse("tr").expect("valid selector"));
static HEADER_CELL: LazyLock<Selector> =
    LazyLock::new(|| Selector::parse("th").expect("valid selector"));
static DATA_CELL: LazyLock<Selector> =
    LazyLock::new(|| Selector::parse("td").expect("valid selector"));

/// The text of a cell, cleaned the way every parser has always cleaned it:
/// trimmed, with VTOP's tabs and line breaks removed.
pub fn clean(cell: &ElementRef) -> String {
    cell.text()
        .collect::<Vec<_>>()
        .join("")
        .trim()
        .replace(['\t', '\n'], "")
}

/// [`clean`] for a cell that may not exist: a missing cell reads as empty
/// instead of panicking on an out-of-range index.
pub fn clean_at(cells: &[ElementRef], index: usize) -> String {
    cells.get(index).map(clean).unwrap_or_default()
}

/// Lower-case, punctuation-free, single-spaced header text, so `"Sl.No."`,
/// `" Sl. No "` and `"sl no"` compare equal.
pub fn normalise_header(text: &str) -> String {
    let cleaned: String = text
        .chars()
        .map(|c| if c.is_alphanumeric() { c.to_ascii_lowercase() } else { ' ' })
        .collect();
    cleaned.split_whitespace().collect::<Vec<_>>().join(" ")
}

/// One column a parser needs and how to recognise it.
pub struct Column {
    /// Header texts that identify the column, best first. A header matches an
    /// alias when it equals it or starts with it (both normalised), so
    /// `"attended"` matches `"Attended Classes"` but never `"Total Classes"`.
    pub aliases: &'static [&'static str],
    /// The position the column had when the parser was written, used only when
    /// the headers are not recognised.
    pub fallback: usize,
    /// A required column that cannot be found makes the whole header match
    /// fail; an optional one is simply left out.
    pub required: bool,
}

impl Column {
    pub const fn required(aliases: &'static [&'static str], fallback: usize) -> Self {
        Column { aliases, fallback, required: true }
    }
    pub const fn optional(aliases: &'static [&'static str], fallback: usize) -> Self {
        Column { aliases, fallback, required: false }
    }
}

/// Where each requested column is, in the order the [`Column`]s were given.
#[derive(Debug, Clone)]
pub struct Layout {
    positions: Vec<Option<usize>>,
    /// `true` when the positions were read from the page's own headers; `false`
    /// when the headers were not recognised and the fixed fallbacks are in use.
    pub from_headers: bool,
}

impl Layout {
    /// Position of the `n`th requested column, `None` for an optional column
    /// the page does not have.
    pub fn at(&self, n: usize) -> Option<usize> {
        self.positions.get(n).copied().flatten()
    }

    /// The text of the `n`th requested column in a row, empty when the column
    /// is absent or the row is too short.
    pub fn text(&self, cells: &[ElementRef], n: usize) -> String {
        self.at(n).map(|i| clean_at(cells, i)).unwrap_or_default()
    }

    /// How many cells a row needs to contain every column of this layout.
    pub fn min_cells(&self) -> usize {
        self.positions.iter().flatten().max().map_or(0, |m| m + 1)
    }
}

/// Matches `columns` against already-normalised `headers`.
///
/// Every required column must be found, each in a header no other column has
/// claimed, or the headers are treated as unrecognised and the fixed fallback
/// positions are returned instead.
pub fn resolve(headers: &[String], columns: &[Column]) -> Layout {
    let mut taken = vec![false; headers.len()];
    let mut positions: Vec<Option<usize>> = Vec::with_capacity(columns.len());
    let mut all_required = true;

    for column in columns {
        let mut found = None;
        'aliases: for alias in column.aliases {
            for (i, header) in headers.iter().enumerate() {
                if !taken[i] && (header == alias || header.starts_with(&format!("{alias} "))) {
                    found = Some(i);
                    break 'aliases;
                }
            }
        }
        match found {
            Some(i) => taken[i] = true,
            None if column.required => all_required = false,
            None => {}
        }
        positions.push(found);
    }

    if all_required && !headers.is_empty() {
        Layout { positions, from_headers: true }
    } else {
        Layout {
            positions: columns.iter().map(|c| Some(c.fallback)).collect(),
            from_headers: false,
        }
    }
}

/// Whether a row is a header row: it has `<th>` cells, or VTOP has marked it
/// with a `tableHeader` class (some pages use plain `<td>` cells for headers).
pub fn is_header_row(row: &ElementRef) -> bool {
    row.select(&HEADER_CELL).next().is_some()
        || row
            .value()
            .attr("class")
            .is_some_and(|c| c.to_ascii_lowercase().contains("header"))
}

/// The header texts of a table: the cells of the first header row of its own
/// (not of a table nested inside it), normalised.
fn header_texts(table: ElementRef) -> Vec<String> {
    let first_row_id = table.select(&ROW).next().map(|r| r.id());
    for row in table.select(&ROW) {
        // Skip rows that belong to a table nested inside this one.
        let owner = row
            .ancestors()
            .filter_map(ElementRef::wrap)
            .find(|e| e.value().name() == "table");
        if owner.map(|t| t.id()) != Some(table.id()) {
            continue;
        }
        // The very first row of a table counts as its header even when VTOP
        // gives it neither `<th>` cells nor a header class.
        if !is_header_row(&row) && first_row_id != Some(row.id()) {
            continue;
        }
        let cell_selector = if row.select(&HEADER_CELL).next().is_some() {
            &*HEADER_CELL
        } else {
            &*DATA_CELL
        };
        let headers: Vec<String> = row
            .select(cell_selector)
            .map(|c| normalise_header(&c.text().collect::<String>()))
            .collect();
        if !headers.is_empty() {
            return headers;
        }
    }
    Vec::new()
}

/// Finds the layout of `columns` in whichever table of the document has
/// matching headers, or the fixed fallback layout when no table does.
pub fn find_layout(document: &Html, columns: &[Column]) -> Layout {
    for table in document.select(&TABLE) {
        let headers = header_texts(table);
        if headers.len() < 2 {
            continue;
        }
        let layout = resolve(&headers, columns);
        if layout.from_headers {
            return layout;
        }
    }
    resolve(&[], columns)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn headers(list: &[&str]) -> Vec<String> {
        list.iter().map(|h| normalise_header(h)).collect()
    }

    #[test]
    fn normalises_punctuation_and_case() {
        assert_eq!(normalise_header(" Sl.No. "), "sl no");
        assert_eq!(normalise_header("L T P J C"), "l t p j c");
        assert_eq!(normalise_header("Attendance\n  Percentage"), "attendance percentage");
    }

    #[test]
    fn finds_columns_wherever_they_are() {
        let cols = [
            Column::required(&["attended"], 5),
            Column::required(&["total"], 6),
        ];
        let before = resolve(&headers(&["Sl.No.", "Attended Classes", "Total Classes"]), &cols);
        assert!(before.from_headers);
        assert_eq!((before.at(0), before.at(1)), (Some(1), Some(2)));

        // A new column inserted in front shifts both by one.
        let after = resolve(
            &headers(&["Select", "Sl.No.", "Attended Classes", "Total Classes"]),
            &cols,
        );
        assert_eq!((after.at(0), after.at(1)), (Some(2), Some(3)));
    }

    #[test]
    fn an_alias_does_not_match_the_wrong_header() {
        let cols = [Column::required(&["class"], 3)];
        // "Attended Classes" contains "class" but does not start with it.
        let layout = resolve(&headers(&["Attended Classes", "Class Detail"]), &cols);
        assert_eq!(layout.at(0), Some(1));
    }

    #[test]
    fn two_columns_never_claim_the_same_header() {
        let cols = [Column::required(&["course"], 2), Column::required(&["course"], 3)];
        let layout = resolve(&headers(&["Course Detail", "Course Code"]), &cols);
        assert_eq!((layout.at(0), layout.at(1)), (Some(0), Some(1)));
    }

    #[test]
    fn unrecognised_headers_fall_back_to_fixed_positions() {
        let cols = [Column::required(&["attended"], 5), Column::optional(&["between"], 8)];
        let layout = resolve(&headers(&["A", "B", "C"]), &cols);
        assert!(!layout.from_headers);
        assert_eq!((layout.at(0), layout.at(1)), (Some(5), Some(8)));
        assert_eq!(layout.min_cells(), 9);
    }

    #[test]
    fn optional_column_may_be_missing_while_headers_still_match() {
        let cols = [Column::required(&["attended"], 5), Column::optional(&["between"], 8)];
        let layout = resolve(&headers(&["Attended Classes", "Total Classes"]), &cols);
        assert!(layout.from_headers);
        assert_eq!(layout.at(1), None);
    }

    #[test]
    fn td_header_rows_marked_as_headers_are_read() {
        let html = r#"<table><tr class="tableHeader"><td>S.No.</td><td>Course Code</td></tr>
            <tr><td>1</td><td>CSE1001</td></tr></table>"#;
        let doc = Html::parse_document(html);
        let table = doc.select(&TABLE).next().unwrap();
        assert_eq!(header_texts(table), vec!["s no", "course code"]);
        let rows: Vec<_> = doc.select(&ROW).collect();
        assert!(is_header_row(&rows[0]));
        assert!(!is_header_row(&rows[1]));
    }

    #[test]
    fn nested_table_headers_do_not_leak_into_the_outer_table() {
        let html = r#"<table id="outer"><tr><th>Sl.No.</th><th>Course Code</th></tr>
            <tr><td colspan="2"><table><tr><th>Mark Title</th><th>Max</th></tr></table></td></tr></table>"#;
        let doc = Html::parse_document(html);
        let outer = doc.select(&TABLE).next().unwrap();
        assert_eq!(header_texts(outer), vec!["sl no", "course code"]);
    }
}
