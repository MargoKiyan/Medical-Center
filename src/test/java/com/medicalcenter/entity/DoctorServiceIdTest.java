package com.medicalcenter.entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DoctorServiceIdTest {
    @Test void equalKeysHaveEqualHashCodes() {
        var a = new DoctorServiceId(1L, 2L); var b = new DoctorServiceId(1L, 2L);
        assertEquals(a, b); assertEquals(b, a); assertEquals(a.hashCode(), b.hashCode());
        assertEquals(a, a);
    }
    @Test void bothComponentsAffectEquality() {
        var a = new DoctorServiceId(1L, 2L);
        assertNotEquals(a, new DoctorServiceId(3L, 2L));
        assertNotEquals(a, new DoctorServiceId(1L, 3L));
        assertNotEquals(a, null); assertNotEquals(a, "key");
    }
    @Test void fullIdentifierRejectsNullComponents() {
        assertThrows(NullPointerException.class, () -> new DoctorServiceId(null, 2L));
        assertThrows(NullPointerException.class, () -> new DoctorServiceId(1L, null));
    }
}
