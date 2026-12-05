package org.springframework.samples.petclinic.ui;

import com.vaadin.flow.component.datepicker.DatePicker;

/**
 * Vaadin 8's {@code DateField} with the format {@code yyyy-MM-dd}, migrated to a {@link DatePicker} that keeps the
 * Vaadin 8 field's own messages.
 */
public final class DateFields {

    /** Vaadin 8's {@code AbstractDateField} default {@code dateOutOfRangeMessage}. */
    public static final String DATE_OUT_OF_RANGE = "Date is out of allowed range";

    private DateFields() {
    }

    public static DatePicker create(String label) {
        DatePicker field = new DatePicker(label);
        DatePicker.DatePickerI18n i18n = new DatePicker.DatePickerI18n();
        i18n.setDateFormat("yyyy-MM-dd");
        i18n.setMinErrorMessage(DATE_OUT_OF_RANGE);
        i18n.setMaxErrorMessage(DATE_OUT_OF_RANGE);
        field.setI18n(i18n);
        return field;
    }
}
