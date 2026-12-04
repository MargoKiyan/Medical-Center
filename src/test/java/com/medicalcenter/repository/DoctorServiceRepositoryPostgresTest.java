package com.medicalcenter.repository;

import com.medicalcenter.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.*;

class DoctorServiceRepositoryPostgresTest extends DoctorRepositoryFixtures {
    @Autowired DoctorServiceRepository offers;
    Doctor activeDoctor,inactiveDoctor; MedicalService activeService,inactiveService,otherService; DoctorService good,inactiveLink;
    @BeforeEach void setup() {
        Specialty sp=specialty("Offer test specialty"); activeDoctor=doctor("offer_doc_a","А",sp,true); inactiveDoctor=doctor("offer_doc_b","Б",sp,false);
        activeService=service("Offer active",true); inactiveService=service("Offer inactive",false); otherService=service("Offer link disabled",true);
        good=offer(activeDoctor,activeService,true); offer(inactiveDoctor,activeService,true); offer(activeDoctor,inactiveService,true); inactiveLink=offer(activeDoctor,otherService,false); flushAndClear();
    }
    @Test void findsAndChecksCompositeIdentifier() { var id=new DoctorServiceId(activeDoctor.getId(),activeService.getId()); assertTrue(offers.existsById(id)); assertEquals(id,offers.findById(id).orElseThrow().getId()); assertFalse(offers.existsById(new DoctorServiceId(Long.MAX_VALUE,activeService.getId()))); }
    @Test void savesAndReadsAfterFlushAndClear() { var s=service("New offer service",true); var link=offers.saveAndFlush(new DoctorService(em.find(Doctor.class,activeDoctor.getId()),s)); var id=link.getId(); em.clear(); assertTrue(offers.findById(id).orElseThrow().getActive()); }
    @Test void listsServicesOfDoctor() { assertEquals(3,offers.findByDoctor_Id(activeDoctor.getId()).size()); assertTrue(offers.findByDoctor_Id(Long.MAX_VALUE).isEmpty()); }
    @Test void listsDoctorsOfService() { assertEquals(2,offers.findByMedicalService_Id(activeService.getId()).size()); }
    @Test void excludesInactiveDoctorFromAvailableOffers() { assertTrue(offers.findByDoctor_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue(inactiveDoctor.getId()).isEmpty()); assertEquals(1,offers.findByMedicalService_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue(activeService.getId()).size()); }
    @Test void excludesInactiveServiceFromAvailableOffers() { assertTrue(offers.findByMedicalService_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue(inactiveService.getId()).isEmpty()); assertEquals(java.util.List.of(good.getId()),offers.findByDoctor_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue(activeDoctor.getId()).stream().map(DoctorService::getId).toList()); }
    @Test void excludesInactiveAssociationFromAvailableOffers() { assertTrue(offers.findByMedicalService_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue(otherService.getId()).isEmpty()); assertFalse(inactiveLink.getActive()); }
}
