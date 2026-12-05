package org.springframework.samples.petclinic.ui;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ViewParamsTests {

    @Test
    void parsesParameters() {
        assertThat(ViewParams.intAt("3/7", 0)).contains(3);
        assertThat(ViewParams.intAt("3/7", 1)).contains(7);
        assertThat(ViewParams.intAt("3", 1)).isEmpty();
        assertThat(ViewParams.intAt("abc", 0)).isEmpty();
        assertThat(ViewParams.isNewAt("3/new", 1)).isTrue();
        assertThat(ViewParams.isNewAt("3", 1)).isTrue();
        assertThat(ViewParams.isNewAt("3/7", 1)).isFalse();
        assertThat(ViewParams.isNewAt("", 0)).isTrue();
    }
}
