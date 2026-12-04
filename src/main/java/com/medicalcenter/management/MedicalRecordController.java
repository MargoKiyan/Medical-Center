package com.medicalcenter.management;

import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class MedicalRecordController {
    private final MedicalRecordService medical;private final VisitHistoryService visits;
    public MedicalRecordController(MedicalRecordService medical,VisitHistoryService visits){this.medical=medical;this.visits=visits;}
    @PostMapping("/appointments/{id}/complete") public Object complete(@PathVariable Long id,@Valid @RequestBody MedicalRecordService.Complete input){return medical.complete(id,input);}
    @GetMapping("/appointments/{id}/medical-record") public Object byAppointment(@PathVariable Long id){return medical.byAppointment(id);}
    @GetMapping("/medical-records/{id}") public Object get(@PathVariable Long id){return medical.get(id);}
    @GetMapping("/medical-records") public Object list(@RequestParam(required=false) Long patientId,@RequestParam(required=false) Instant from,@RequestParam(required=false) Instant to,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return medical.search(patientId,from,to,page,size);}
    @GetMapping("/patients/{id}/visit-history") public Object history(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return visits.list(id,page,size);}
}
