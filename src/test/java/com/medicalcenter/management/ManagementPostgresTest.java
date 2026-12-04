package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.*;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres") @Transactional
class ManagementPostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry) {
        String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");registry.add("spring.datasource.url",()->url);
    }
    @Autowired EntityManager em; @Autowired RoleRepository roles; @Autowired UserRepository users; @Autowired UserManagementService userService;
    @Autowired SpecialtyService specialties; @Autowired DoctorManagementService doctors; @Autowired MedicalServiceManagementService medical;
    @Autowired DoctorServiceManagementService links; @Autowired PasswordEncoder encoder; @Autowired com.medicalcenter.security.MedicalUserDetailsService details;
    @BeforeEach void setup() {em.persist(new User("mgmt_admin","hash",roles.findByName(UserRole.ADMIN).orElseThrow()));em.flush();auth("mgmt_admin",UserRole.ADMIN);}
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    private void auth(String name,UserRole role){SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(name,null,List.of(new SimpleGrantedAuthority("ROLE_"+role.name()))));}
    private UserManagementService.UserInfo user(String name,UserRole role){return userService.create(new UserManagementService.CreateUser(name,"synthetic-password-123",role));}
    private SpecialtyService.Info specialty(){return specialties.create(new SpecialtyService.Input("Тестова спеціальність","Опис"));}
    private DoctorManagementService.Info doctor(Long userId,Long spId){return doctors.create(new DoctorManagementService.Create(userId,spId,"Тестовий","Лікар",null,null,null,LocalDate.of(2020,1,1),null));}
    private MedicalServiceManagementService.Input input(String name,BigDecimal price,int duration){return new MedicalServiceManagementService.Input(name,"Опис",price,duration);}
    @Test void createsAllRolesAndHashesPassword() {
        for(var role:UserRole.values()){var created=user("new_"+role.name().toLowerCase(),role);em.clear();var stored=users.findByUsername(created.username()).orElseThrow();assertEquals(role,stored.getRole().getName());assertTrue(encoder.matches("synthetic-password-123",stored.getPasswordHash()));}
    }
    @Test void newlyCreatedUserCanAuthenticate() {
        var u=user("new_login",UserRole.DOCTOR);
        var provider=new org.springframework.security.authentication.dao.DaoAuthenticationProvider(details);provider.setPasswordEncoder(encoder);
        assertTrue(provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(u.username(),"synthetic-password-123")).isAuthenticated());
    }
    @Test void serviceEditsPreserveBookedPriceAndDuration() {
        var u=user("history_doctor",UserRole.DOCTOR);var sp=specialty();var d=doctor(u.id(),sp.id());
        var svc=medical.create(input("Historical service",new BigDecimal("10.00"),30));links.assign(d.id(),svc.id());
        var patient=new Patient("MGMT-HIST","Тест","Пацієнт",LocalDate.of(1990,1,1),"000");em.persist(patient);
        var offer=em.find(DoctorService.class,new DoctorServiceId(d.id(),svc.id()));var creator=users.findByUsername("mgmt_admin").orElseThrow();
        var a=new Appointment(patient,offer,creator,java.time.Instant.parse("2030-01-02T09:00:00Z"),java.time.Instant.parse("2030-01-02T09:30:00Z"),new BigDecimal("10.00"));em.persist(a);em.flush();Long id=a.getId();
        medical.update(svc.id(),input("Historical service",new BigDecimal("22.50"),45));em.clear();var saved=em.find(Appointment.class,id);
        assertEquals(new BigDecimal("10.00"),saved.getPriceAtBooking());assertEquals(1800,java.time.Duration.between(saved.getStartAt(),saved.getEndAt()).toSeconds());
    }
    @Test void rejectsInvalidUsernameAndPassword() {
        assertThrows(IllegalArgumentException.class,()->userService.create(new UserManagementService.CreateUser("й","synthetic-password-123",UserRole.DOCTOR)));
        assertThrows(IllegalArgumentException.class,()->userService.create(new UserManagementService.CreateUser("valid_name","short",UserRole.DOCTOR)));
        assertThrows(IllegalArgumentException.class,()->userService.create(new UserManagementService.CreateUser("valid_name","я".repeat(37),UserRole.DOCTOR)));
    }
    @Test void rejectsDuplicateLogin() {user("unique_login",UserRole.DOCTOR);assertThrows(ManagementException.class,()->user("UNIQUE_LOGIN",UserRole.DOCTOR));}
    @Test void rejectsSelfDeactivationAndRoleChange() {
        Long id=users.findByUsername("mgmt_admin").orElseThrow().getId();
        assertThrows(ManagementException.class,()->userService.setActive(id,false));
        assertThrows(ManagementException.class,()->userService.changeRole(id,UserRole.DOCTOR));
    }
    @Test void createsAndEditsSpecialty() {var x=specialty();var updated=specialties.update(x.id(),new SpecialtyService.Input("Інша назва","Новий опис"));assertEquals("Інша назва",updated.name());}
    @Test void createsDoctorAndProtectsAccountLink() {
        var u=user("new_doc",UserRole.DOCTOR);var sp=specialty();var d=doctor(u.id(),sp.id());
        assertEquals(u.id(),d.userId());assertThrows(ManagementException.class,()->doctor(u.id(),sp.id()));
        assertThrows(ManagementException.class,()->userService.changeRole(u.id(),UserRole.RECEPTIONIST));
    }
    @Test void rejectsDoctorProfileForWrongRole() {var u=user("not_doctor",UserRole.RECEPTIONIST);var sp=specialty();assertThrows(ManagementException.class,()->doctor(u.id(),sp.id()));}
    @Test void validatesPriceAndDuration() {
        assertThrows(jakarta.validation.ConstraintViolationException.class,()->medical.create(input("price too precise",new BigDecimal("1.001"),30)));
        assertThrows(jakarta.validation.ConstraintViolationException.class,()->medical.create(input("price too large",new BigDecimal("100000000.00"),30)));
        assertThrows(jakarta.validation.ConstraintViolationException.class,()->medical.create(input("duration zero",BigDecimal.ONE,0)));
    }
    @Test void editsServiceAndReactivatesSameDoctorServiceLink() {
        var u=user("link_doctor",UserRole.DOCTOR);var sp=specialty();var doc=doctor(u.id(),sp.id());
        var svc=medical.create(input("Link service",new BigDecimal("10.00"),30));
        var first=links.assign(doc.id(),svc.id());assertTrue(first.available());
        links.setActive(doc.id(),svc.id(),false);var reactivated=links.assign(doc.id(),svc.id());assertTrue(reactivated.active());
        assertEquals(1,links.list(doc.id(),0,20).getTotalElements());
        var edited=medical.update(svc.id(),input("Link service",new BigDecimal("22.50"),45));assertEquals(new BigDecimal("22.50"),edited.price());
    }
    @Test void receptionistCanReadButCannotModifyAndDoctorIsDenied() {
        var reception=user("mgmt_reception",UserRole.RECEPTIONIST);var doctor=user("mgmt_doctor",UserRole.DOCTOR);
        auth(reception.username(),UserRole.RECEPTIONIST);assertDoesNotThrow(()->specialties.search(null,0,20,"name",false));
        assertThrows(AccessDeniedException.class,()->specialties.create(new SpecialtyService.Input("Forbidden",null)));
        assertThrows(AccessDeniedException.class,()->userService.search(null,null,null,0,20,"id",false));
        auth(doctor.username(),UserRole.DOCTOR);assertThrows(AccessDeniedException.class,()->medical.search(null,null,0,20,"name",false));
    }
}
