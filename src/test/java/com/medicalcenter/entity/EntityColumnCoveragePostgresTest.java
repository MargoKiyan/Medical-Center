package com.medicalcenter.entity;

import jakarta.persistence.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.lang.reflect.Field;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class EntityColumnCoveragePostgresTest extends AppointmentTestSupport {
    @Autowired EntityManagerFactory factory;
    @Test void allEntityColumnsMatchPostgresCatalogue() {
        var mapped = new TreeMap<String, Set<String>>();
        factory.getMetamodel().getEntities().forEach(entity -> {
            Class<?> type=entity.getJavaType(); Table table=type.getAnnotation(Table.class);
            Set<String> columns=new TreeSet<>(); collect(type,columns);
            mapped.put(table.name(),columns);
        });
        assertEquals(10,mapped.size());
        var actual=new TreeMap<String,Set<String>>();
        jdbc.query("select table_name,column_name from information_schema.columns where table_schema='public' and table_name in ('roles','users','patients','specialties','doctors','medical_services','doctor_services','doctor_schedules','appointments','medical_records')", rs -> {
            actual.computeIfAbsent(rs.getString(1),key -> new TreeSet<>()).add(rs.getString(2));
        });
        assertEquals(actual,mapped);
        assertEquals(72,mapped.values().stream().mapToInt(Set::size).sum());
    }
    private static void collect(Class<?> type, Set<String> columns) {
        for (Field field:type.getDeclaredFields()) {
            Column col=field.getAnnotation(Column.class);
            if(col!=null) columns.add(col.name());
            JoinColumn join=field.getAnnotation(JoinColumn.class);
            if(join!=null) columns.add(join.name());
            JoinColumns joins=field.getAnnotation(JoinColumns.class);
            if(joins!=null) for(JoinColumn item:joins.value()) columns.add(item.name());
            if(field.isAnnotationPresent(EmbeddedId.class)) collect(field.getType(),columns);
        }
    }
}
