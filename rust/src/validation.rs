//! Field validation with the Flow application's messages: Bean Validation's for the constraints of its entities, the
//! Binder's for the forms' own rules.

use std::collections::BTreeMap;

/// The message of each invalid field, by the field's name in the form.
pub type FieldErrors = BTreeMap<&'static str, String>;

/// `@NotBlank`.
pub const NOT_BLANK: &str = "must not be blank";
/// A Binder's `asRequired("is required")`.
pub const REQUIRED: &str = "is required";

/// `@NotBlank`: some character that is not whitespace.
pub fn is_blank(value: &str) -> bool {
    value.trim().is_empty()
}

/// `@Digits(integer, fraction)`'s message.
pub fn digits_message(integer: u32, fraction: u32) -> String {
    format!("numeric value out of bounds (<{integer} digits>.<{fraction} digits> expected)")
}

/// `@Digits(integer, fraction)` on a string, as Hibernate Validator checks it: the string is a Java `BigDecimal`
/// (an optional sign, digits with an optional point, an optional exponent; no spaces), with at most `integer` digits
/// before the point and `fraction` after it, counted as `BigDecimal` counts them: `"12.0"` has one fraction digit,
/// `"1e3"` four integer digits, leading zeros don't count.
///
/// Java takes any Unicode decimal digit; this takes ASCII digits only.
pub fn has_digits(value: &str, integer: u32, fraction: u32) -> bool {
    let Some((unscaled, scale)) = parse_big_decimal(value) else {
        return false;
    };
    let significant = unscaled.trim_start_matches('0');
    let precision = significant.len().max(1) as i64;
    let integer_length = precision - scale;
    let fraction_length = scale.max(0);
    integer_length <= i64::from(integer) && fraction_length <= i64::from(fraction)
}

/// The digits of the unscaled value and the scale of a `BigDecimal` written as `value`, or `None` when
/// `new BigDecimal(value)` would throw.
fn parse_big_decimal(value: &str) -> Option<(String, i64)> {
    let unsigned = value.strip_prefix(['+', '-']).unwrap_or(value);
    let (number, exponent) = match unsigned.find(['e', 'E']) {
        Some(at) => (&unsigned[..at], Some(&unsigned[at + 1..])),
        None => (unsigned, None),
    };
    let (whole, fractional) = number.split_once('.').unwrap_or((number, ""));
    let all_digits = |s: &str| s.bytes().all(|b| b.is_ascii_digit());
    if whole.len() + fractional.len() == 0 || !all_digits(whole) || !all_digits(fractional) {
        return None;
    }
    let exponent: i64 = match exponent {
        None => 0,
        Some(e) => {
            let digits = e.strip_prefix(['+', '-']).unwrap_or(e);
            if digits.is_empty() || !all_digits(digits) {
                return None;
            }
            e.parse().ok()?
        }
    };
    Some((format!("{whole}{fractional}"), fractional.len() as i64 - exponent))
}

#[cfg(test)]
mod tests {
    use super::*;

    /// What the Flow application's `@Digits(integer = 10, fraction = 0)` telephone accepts, read from it.
    #[test]
    fn digits_as_the_flow_application_checks_them() {
        for valid in ["1234567890", "0401234567", "+123", "-123", "1e3", "12.", "0"] {
            assert!(has_digits(valid, 10, 0), "{valid:?} is valid");
        }
        for invalid in ["", "  ", " 123", "12345678901", "1E12", "12.5", "12.0", "0012345678901", "1_000", "call me"] {
            assert!(!has_digits(invalid, 10, 0), "{invalid:?} is invalid");
        }
    }

    #[test]
    fn rejects_what_big_decimal_rejects() {
        for invalid in [".", "+", "1e", "1e+", "e3", "1.2.3", "1e3.5", "--1"] {
            assert!(parse_big_decimal(invalid).is_none(), "{invalid:?}");
        }
        assert_eq!(parse_big_decimal(".5"), Some(("5".to_owned(), 1)));
        assert_eq!(parse_big_decimal("1.5e-2"), Some(("15".to_owned(), 3)));
    }

    #[test]
    fn messages_are_bean_validation_ones() {
        assert_eq!(digits_message(10, 0), "numeric value out of bounds (<10 digits>.<0 digits> expected)");
        assert!(is_blank(" \t"));
        assert!(!is_blank(" a "));
    }
}
