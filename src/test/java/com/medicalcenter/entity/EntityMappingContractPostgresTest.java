package com.medicalcenter.entity;

import com.medicalcenter.enums.*;
import com.medicalcenter.validation.*;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.persister.entity.EntityPersister;
import org.hibernate.type.SqlTypes;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class EntityMappingContractPostgresTest extends AppointmentTestSupport {
    @Autowired EntityManagerFactory factory;
    record Spec(String table,String entity,String column,String attribute,String javaType,String sqlType,boolean nullable,Set<String> flags) {}
    record Physical(String type,boolean nullable,Integer length,Integer precision,Integer scale,Integer temporal,boolean identity,Set<String> flags) {}
    private List<Spec> contract() throws Exception {
        try(var in=Objects.requireNonNull(getClass().getResourceAsStream("/entity-mapping-contract.txt"))) {
            return new String(in.readAllBytes(),StandardCharsets.UTF_8).lines().map(line->{
                String[] x=line.split("\\|",-1); return new Spec(x[0],x[1],x[2],x[3],x[4],x[5],x[6].equals("?"),x[7].isEmpty()?Set.of():Set.of(x[7].split(",")));
            }).toList();
        }
    }
    private static String key(String table,String column) { return table+"."+column; }
    private Map<String,Physical> catalog() {
        var out=new HashMap<String,Physical>();
        jdbc.query("""
            select c.table_name,c.column_name,c.data_type,c.is_nullable,c.character_maximum_length,
              c.numeric_precision,c.numeric_scale,c.datetime_precision,c.is_identity,
              exists(select 1 from pg_constraint k join pg_class t on t.oid=k.conrelid join pg_namespace n on n.oid=t.relnamespace join pg_attribute a on a.attrelid=t.oid and a.attnum=any(k.conkey) where n.nspname='public' and t.relname=c.table_name and a.attname=c.column_name and k.contype='p'),
              exists(select 1 from pg_constraint k join pg_class t on t.oid=k.conrelid join pg_namespace n on n.oid=t.relnamespace join pg_attribute a on a.attrelid=t.oid and a.attnum=any(k.conkey) where n.nspname='public' and t.relname=c.table_name and a.attname=c.column_name and k.contype='u'),
              exists(select 1 from pg_constraint k join pg_class t on t.oid=k.conrelid join pg_namespace n on n.oid=t.relnamespace join pg_attribute a on a.attrelid=t.oid and a.attnum=any(k.conkey) where n.nspname='public' and t.relname=c.table_name and a.attname=c.column_name and k.contype='f')
            from information_schema.columns c where c.table_schema='public' and c.table_name in ('roles','users','patients','specialties','doctors','medical_services','doctor_services','doctor_schedules','appointments','medical_records')
            """,rs->{ var flags=new HashSet<String>(); if(rs.getBoolean(10))flags.add("pk"); if(rs.getBoolean(11))flags.add("uq"); if(rs.getBoolean(12))flags.add("fk");
                out.put(key(rs.getString(1),rs.getString(2)),new Physical(rs.getString(3),rs.getString(4).equals("YES"),rs.getObject(5,Integer.class),rs.getObject(6,Integer.class),rs.getObject(7,Integer.class),rs.getObject(8,Integer.class),rs.getString(9).equals("YES"),flags)); });
        return out;
    }
    private static List<String> differences(Spec s,Physical p) {
        var errors=new ArrayList<String>();
        if(p==null) return List.of(key(s.table,s.column)+" missing");
        String type=s.sqlType.startsWith("varchar")?"character varying":s.sqlType.startsWith("numeric")?"numeric":s.sqlType.equals("timestamptz")?"timestamp with time zone":s.sqlType.equals("time0")?"time without time zone":s.sqlType;
        compare(errors,s,"type",type,p.type); compare(errors,s,"nullable",s.nullable,p.nullable);
        if(s.sqlType.startsWith("varchar")) compare(errors,s,"length",Integer.parseInt(s.sqlType.substring(7)),p.length);
        if(s.sqlType.startsWith("numeric")) { compare(errors,s,"precision",10,p.precision); compare(errors,s,"scale",2,p.scale); }
        if(s.sqlType.equals("time0"))compare(errors,s,"time precision",0,p.temporal);
        if(s.sqlType.equals("timestamptz"))compare(errors,s,"timestamp precision",6,p.temporal);
        compare(errors,s,"identity",s.flags.contains("pk")&&!s.table.equals("doctor_services"),p.identity);
        compare(errors,s,"constraint membership",s.flags,p.flags); return errors;
    }
    private static void compare(List<String> errors,Spec s,String property,Object expected,Object actual) {
        if(!Objects.equals(expected,actual)) errors.add(key(s.table,s.column)+" "+property+" expected="+expected+" actual="+actual);
    }
    @Test void physicalColumnsMatchIndependentContract() throws Exception {
        var specs=contract(); var data=catalog(); assertEquals(72,specs.size()); assertEquals(72,data.size());
        var errors=new ArrayList<String>(); for(var spec:specs) errors.addAll(differences(spec,data.get(key(spec.table,spec.column))));
        assertTrue(errors.isEmpty(),()->String.join("\n",errors));
    }
    @Test void javaAttributesAndHibernateColumnsMatchContract() throws Exception {
        var sf=factory.unwrap(SessionFactoryImplementor.class);
        for(var s:contract()) {
            String context=key(s.table,s.column)+" Java attribute "+s.attribute;
            Class<?> entity=Class.forName("com.medicalcenter.entity."+s.entity);
            assertNotNull(factory.getMetamodel().entity(entity),context);
            String[] path=s.attribute.split("\\."); Field f=entity.getDeclaredField(path[0]);
            if(path.length>1) f=f.getType().getDeclaredField(path[1]);
            assertEquals(s.javaType,f.getType().getSimpleName(),context+" Java type");
            EntityPersister persister=sf.getMappingMetamodel().getEntityDescriptor(entity);
            assertEquals(s.table,persister.getTableName(),context+" Hibernate table");
            String[] columns=path[0].equals("id") ? persister.getIdentifierColumnNames() : persister.getPropertyColumnNames(path[0]);
            assertTrue(Arrays.asList(columns).contains(s.column),context+" effective Hibernate columns "+Arrays.toString(columns));
        }
    }
    @Test void identityAndAssociationAnnotationsAreConsistent() throws Exception {
        for(var s:contract()) {
            Class<?> entity=Class.forName("com.medicalcenter.entity."+s.entity);
            if(s.column.equals("id")) { Field f=entity.getDeclaredField("id"); assertEquals(GenerationType.IDENTITY,f.getAnnotation(GeneratedValue.class).strategy(),key(s.table,s.column)); }
            Field f=entity.getDeclaredField(s.attribute.split("\\.")[0]);
            if(f.isAnnotationPresent(ManyToOne.class)) { var a=f.getAnnotation(ManyToOne.class); assertEquals(FetchType.LAZY,a.fetch()); assertFalse(a.optional()); assertFalse(Arrays.asList(a.cascade()).contains(CascadeType.REMOVE)); assertFalse(Arrays.asList(a.cascade()).contains(CascadeType.ALL)); }
            if(f.isAnnotationPresent(OneToOne.class)) { var a=f.getAnnotation(OneToOne.class); assertEquals(FetchType.LAZY,a.fetch()); assertFalse(a.optional()); assertTrue(f.getAnnotation(JoinColumn.class).unique()); assertFalse(Arrays.asList(a.cascade()).contains(CascadeType.REMOVE)); assertFalse(Arrays.asList(a.cascade()).contains(CascadeType.ALL)); }
        }
        assertTrue(DoctorService.class.getDeclaredField("id").isAnnotationPresent(EmbeddedId.class));
        assertEquals("doctorId",DoctorService.class.getDeclaredField("doctor").getAnnotation(MapsId.class).value());
        assertEquals("serviceId",DoctorService.class.getDeclaredField("medicalService").getAnnotation(MapsId.class).value());
        assertEquals(SqlTypes.LOCAL_TIME,DoctorSchedule.class.getDeclaredField("startTime").getAnnotation(JdbcTypeCode.class).value());
        assertEquals(SqlTypes.LOCAL_TIME,DoctorSchedule.class.getDeclaredField("endTime").getAnnotation(JdbcTypeCode.class).value());
        for(String name:List.of("startTime","endTime")) assertTrue(DoctorSchedule.class.getDeclaredField(name).isAnnotationPresent(SecondPrecision.class));
        for(String name:List.of("startAt","endAt")) assertTrue(Appointment.class.getDeclaredField(name).isAnnotationPresent(MicrosecondPrecision.class));
        for(Class<?> type:List.of(User.class,Patient.class,Appointment.class,MedicalRecord.class)) assertFalse(type.getDeclaredField("createdAt").getAnnotation(Column.class).updatable());
        for(Field f:List.of(Role.class.getDeclaredField("name"),Patient.class.getDeclaredField("gender"),Appointment.class.getDeclaredField("status"))) assertEquals(EnumType.STRING,f.getAnnotation(Enumerated.class).value());
        for(Field f:List.of(MedicalService.class.getDeclaredField("price"),Appointment.class.getDeclaredField("priceAtBooking"))) { assertEquals(BigDecimal.class,f.getType()); assertEquals(10,f.getAnnotation(Column.class).precision()); assertEquals(2,f.getAnnotation(Column.class).scale()); }
    }
    @Test void foreignKeysMatchTargetTablesAndColumnPairs() {
        List<String> actual=jdbc.queryForList("""
          select t.relname||':'||array_to_string(array(select a.attname from unnest(c.conkey) with ordinality z(n,i) join pg_attribute a on a.attrelid=t.oid and a.attnum=z.n order by z.i),',')||'->'||r.relname||':'||array_to_string(array(select a.attname from unnest(c.confkey) with ordinality z(n,i) join pg_attribute a on a.attrelid=r.oid and a.attnum=z.n order by z.i),',')
          from pg_constraint c join pg_class t on t.oid=c.conrelid join pg_class r on r.oid=c.confrelid join pg_namespace n on n.oid=t.relnamespace where c.contype='f' and n.nspname='public' order by 1
          """,String.class);
        var expected=List.of("users:role_id->roles:id","doctors:user_id->users:id","doctors:specialty_id->specialties:id","doctor_services:doctor_id->doctors:id","doctor_services:service_id->medical_services:id","doctor_schedules:doctor_id->doctors:id","appointments:patient_id->patients:id","appointments:doctor_id,service_id->doctor_services:doctor_id,service_id","appointments:created_by->users:id","medical_records:appointment_id->appointments:id");
        assertEquals(new TreeSet<>(expected),new TreeSet<>(actual)); assertEquals(10,actual.size());
    }
    @Test void enumCheckConstraintsMatchJavaValues() {
        Map<String,Class<? extends Enum<?>>> enums=Map.of("chk_roles_name",UserRole.class,"chk_patients_gender",Gender.class,"chk_appointments_status",AppointmentStatus.class);
        for(var entry:enums.entrySet()) {
            String expression=jdbc.queryForObject("select pg_get_constraintdef(oid) from pg_constraint where conname=? and connamespace='public'::regnamespace",String.class,entry.getKey());
            var matcher=java.util.regex.Pattern.compile("'([^']+)'::(?:character varying|text)").matcher(expression);
            Set<String> actual=new TreeSet<>(); while(matcher.find()) actual.add(matcher.group(1));
            Set<String> expected=new TreeSet<>(); for(var value:entry.getValue().getEnumConstants()) expected.add(value.name());
            assertEquals(expected,actual,entry.getKey()+" allowed values; expression="+expression);
        }
    }
    @Test void hibernateHasNoDuplicateWritablePropertyColumns() throws Exception {
        var sf=factory.unwrap(SessionFactoryImplementor.class);
        Set<String> visited=new HashSet<>();
        for(var spec:contract()) {
            if(!visited.add(spec.entity)) continue;
            Class<?> type=Class.forName("com.medicalcenter.entity."+spec.entity);
            var p=sf.getMappingMetamodel().getEntityDescriptor(type);
            String[] names=p.getPropertyNames(); boolean[] inserts=p.getPropertyInsertability(),updates=p.getPropertyUpdateability();
            var insertsSeen=new HashMap<String,String>(); var updatesSeen=new HashMap<String,String>();
            for(int i=0;i<names.length;i++) for(String col:p.getPropertyColumnNames(names[i])) {
                if(inserts[i]) assertNull(insertsSeen.putIfAbsent(col,names[i]),spec.table+"."+col+" duplicate INSERT writer "+names[i]);
                if(updates[i]) assertNull(updatesSeen.putIfAbsent(col,names[i]),spec.table+"."+col+" duplicate UPDATE writer "+names[i]);
            }
        }
    }
    @Test void embeddedCompositeKeyAndAssociationColumnsAreOrdered() throws Exception {
        String primary=jdbc.queryForObject("select string_agg(a.attname,',' order by k.ord) from pg_constraint c join pg_class t on t.oid=c.conrelid join pg_namespace n on n.oid=t.relnamespace cross join lateral unnest(c.conkey) with ordinality k(num,ord) join pg_attribute a on a.attrelid=t.oid and a.attnum=k.num where n.nspname='public' and t.relname='doctor_services' and c.contype='p'",String.class);
        assertEquals("doctor_id,service_id",primary);
        JoinColumn[] columns=Appointment.class.getDeclaredField("doctorService").getAnnotation(JoinColumns.class).value();
        assertEquals(2,columns.length);
        assertEquals("doctor_id",columns[0].name()); assertEquals("doctor_id",columns[0].referencedColumnName());
        assertEquals("service_id",columns[1].name()); assertEquals("service_id",columns[1].referencedColumnName());
    }
    @Test void comparatorDetectsDeliberateDifferences() {
        var s=new Spec("demo","Demo","value","value","String","varchar20",false,Set.of());
        assertTrue(differences(s,new Physical("text",false,20,null,null,null,false,Set.of())).stream().anyMatch(x->x.contains("type")));
        assertTrue(differences(s,new Physical("character varying",false,21,null,null,null,false,Set.of())).stream().anyMatch(x->x.contains("length")));
        assertTrue(differences(s,new Physical("character varying",true,20,null,null,null,false,Set.of())).stream().anyMatch(x->x.contains("nullable")));
        var n=new Spec("demo","Demo","amount","amount","BigDecimal","numeric10,2",false,Set.of());
        assertTrue(differences(n,new Physical("numeric",false,null,9,2,null,false,Set.of())).stream().anyMatch(x->x.contains("precision")));
    }
}
