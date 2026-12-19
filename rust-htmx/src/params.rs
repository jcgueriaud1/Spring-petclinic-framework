//! The parameters after a view's path, as the Vaadin 8 view parameters the Flow application keeps: `"6/8"` for
//! `pet-edit/6/8` (the Flow application's `ViewParams`).

/// The parameters, split at `/`; none for an empty or blank string.
pub fn split(parameters: &str) -> Vec<&str> {
    if parameters.trim().is_empty() { Vec::new() } else { parameters.split('/').collect() }
}

/// The parameter at `index` as a number (a Java `int`), if there is one there that is a number.
pub fn int_at(parameters: &str, index: usize) -> Option<i64> {
    split(parameters).get(index).and_then(|part| part.parse::<i32>().ok()).map(i64::from)
}

/// The parameter at `index` asks for a new item: it is `new`, or there is none.
pub fn is_new_at(parameters: &str, index: usize) -> bool {
    split(parameters).get(index).is_none_or(|part| *part == "new")
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The Flow application's `ViewParamsTests`.
    #[test]
    fn parses_parameters() {
        assert_eq!(int_at("3/7", 0), Some(3));
        assert_eq!(int_at("3/7", 1), Some(7));
        assert_eq!(int_at("3", 1), None);
        assert_eq!(int_at("abc", 0), None);
        assert!(is_new_at("3/new", 1));
        assert!(is_new_at("3", 1));
        assert!(!is_new_at("3/7", 1));
        assert!(is_new_at("", 0));
    }

    #[test]
    fn reads_numbers_as_java_does() {
        assert_eq!(int_at("+5", 0), Some(5));
        assert_eq!(int_at("-3", 0), Some(-3));
        assert_eq!(int_at("007", 0), Some(7));
        assert_eq!(int_at("2147483648", 0), None, "beyond an int");
        assert_eq!(split("  "), Vec::<&str>::new());
    }
}
