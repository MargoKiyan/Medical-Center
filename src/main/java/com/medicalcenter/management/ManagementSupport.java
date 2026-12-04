package com.medicalcenter.management;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;

@Component
public class ManagementSupport {
    private final Validator validator;
    public ManagementSupport(Validator validator) { this.validator=validator; }
    public void validate(Object value) {
        if(value==null) throw new IllegalArgumentException("Перевірте дані");
        var errors=validator.validate(value); if(!errors.isEmpty()) throw new ConstraintViolationException(errors);
    }
    public Pageable page(int page,int size,String sort,boolean desc,Set<String> fields) {
        if(page<0 || size<1 || size>100 || !fields.contains(sort)) throw new IllegalArgumentException("Неприпустимі параметри сторінки");
        Sort order=Sort.by(desc?Sort.Direction.DESC:Sort.Direction.ASC,sort);
        if(!sort.equals("id")) order=order.and(Sort.by("id"));
        return PageRequest.of(page,size,order);
    }
    public static String like(String text) { return "%"+text.strip().toLowerCase(java.util.Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")+"%"; }
    public static RuntimeException conflict(DataIntegrityViolationException ex) {
        for(Throwable c=ex;c!=null;c=c.getCause()) {
            if(c instanceof org.hibernate.exception.ConstraintViolationException v && v.getSQLState()!=null &&
                    (v.getSQLState().equals("23505") || v.getSQLState().equals("23503"))) return ManagementException.conflict("Запис уже існує або пов'язаний з іншими даними");
        }
        return ex;
    }
}
