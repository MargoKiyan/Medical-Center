package com.medicalcenter.management;

import java.util.ArrayList;
import java.util.List;
import org.hibernate.resource.jdbc.spi.StatementInspector;

public class ClinicalSqlCapture implements StatementInspector {
    private static final ThreadLocal<List<String>> QUERIES=ThreadLocal.withInitial(ArrayList::new);
    @Override public String inspect(String sql){QUERIES.get().add(sql);return sql;}
    static void clear(){QUERIES.get().clear();}
    static List<String> queries(){return List.copyOf(QUERIES.get());}
}
