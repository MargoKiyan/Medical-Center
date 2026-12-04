package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.repository.*;
import com.medicalcenter.security.CurrentUserService;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("@currentUserService.hasRole('ADMIN')")
public class DoctorServiceManagementService {
    public record Info(Long doctorId,Long serviceId,String serviceName,boolean active,boolean available) { }
    private final DoctorRepository doctors; private final MedicalServiceRepository services; private final DoctorServiceRepository links; private final ManagementSupport support;
    public DoctorServiceManagementService(DoctorRepository doctors,MedicalServiceRepository services,DoctorServiceRepository links,ManagementSupport support) {this.doctors=doctors;this.services=services;this.links=links;this.support=support;}
    private Info info(DoctorService d) {return new Info(d.getDoctor().getId(),d.getMedicalService().getId(),d.getMedicalService().getName(),d.getActive(),d.getActive()&&d.getDoctor().getActive()&&d.getMedicalService().getActive());}
    @Transactional(readOnly=true) public Page<Info> list(Long doctorId,int page,int size) {
        return links.findByDoctor_Id(doctorId,support.page(page,size,"id",false,Set.of("id"))).map(this::info);
    }
    @Transactional public Info assign(Long doctorId,Long serviceId) {
        var doctor=doctors.lockById(doctorId).orElseThrow(ManagementException::missing);
        var service=services.lockById(serviceId).orElseThrow(ManagementException::missing);
        var id=new DoctorServiceId(doctorId,serviceId);
        var existing=links.findById(id);
        if(existing.isPresent()) { var link=existing.get();link.setActive(true);return info(links.saveAndFlush(link)); }
        try{return info(links.saveAndFlush(new DoctorService(doctor,service)));}catch(DataIntegrityViolationException ex){throw ManagementSupport.conflict(ex);}
    }
    @Transactional public Info setActive(Long doctorId,Long serviceId,boolean active) {
        doctors.lockById(doctorId).orElseThrow(ManagementException::missing);
        services.lockById(serviceId).orElseThrow(ManagementException::missing);
        var link=links.findById(new DoctorServiceId(doctorId,serviceId)).orElseThrow(ManagementException::missing);
        link.setActive(active);return info(links.saveAndFlush(link));
    }
}
