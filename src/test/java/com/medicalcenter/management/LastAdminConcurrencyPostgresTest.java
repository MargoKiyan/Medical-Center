package com.medicalcenter.management;

import com.medicalcenter.entity.User;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.*;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.*;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres")
class LastAdminConcurrencyPostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");registry.add("spring.datasource.url",()->url);}
    @Autowired UserRepository users; @Autowired RoleRepository roles; @Autowired UserManagementService service; @Autowired TransactionTemplate tx; @Autowired JdbcTemplate jdbc;
    @Test void simultaneousDeactivationsCannotRemoveBothAdministrators() throws Exception {
        assertEquals(0,users.countByRole_NameAndActiveTrue(UserRole.ADMIN));
        long[] ids=tx.execute(status->{var role=roles.findByName(UserRole.ADMIN).orElseThrow();var a=users.saveAndFlush(new User("concurrent_admin_a","hash",role));var b=users.saveAndFlush(new User("concurrent_admin_b","hash",role));return new long[]{a.getId(),b.getId()};});
        var executor=Executors.newFixedThreadPool(2);var ready=new CountDownLatch(2);var start=new CountDownLatch(1);
        try {
            var a=executor.submit(()->attempt("concurrent_admin_a",ids[1],ready,start));
            var b=executor.submit(()->attempt("concurrent_admin_b",ids[0],ready,start));
            assertTrue(ready.await(10,TimeUnit.SECONDS));start.countDown();
            int successes=(a.get(20,TimeUnit.SECONDS)?1:0)+(b.get(20,TimeUnit.SECONDS)?1:0);
            assertEquals(1,successes);assertEquals(1,users.countByRole_NameAndActiveTrue(UserRole.ADMIN));
        } finally {
            executor.shutdownNow();executor.awaitTermination(10,TimeUnit.SECONDS);
            jdbc.update("delete from users where username in (?,?)","concurrent_admin_a","concurrent_admin_b");
        }
    }
    private boolean attempt(String username,long target,CountDownLatch ready,CountDownLatch start) throws InterruptedException {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(username,null,List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        try {ready.countDown();start.await();try{service.setActive(target,false);return true;}catch(ManagementException|org.springframework.security.access.AccessDeniedException ex){return false;}}
        finally {SecurityContextHolder.clearContext();}
    }
}
