package com.medicalcenter.management;

import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=4","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres")
class MedicalRecordConcurrencyPostgresTest extends MedicalRecordFixture {
    @DynamicPropertySource static void database(DynamicPropertyRegistry r){isolated(r);}
    @Test void simultaneousCompletionProducesExactlyOneRecord() throws Exception {var pool=Executors.newFixedThreadPool(2);var ready=new CountDownLatch(2);var start=new CountDownLatch(1);try{var a=pool.submit(()->attempt(ready,start));var b=pool.submit(()->attempt(ready,start));assertTrue(ready.await(10,TimeUnit.SECONDS));start.countDown();assertNotEquals(a.get(25,TimeUnit.SECONDS),b.get(25,TimeUnit.SECONDS));assertEquals("COMPLETED",status());assertEquals(1,recordCount());}finally{pool.shutdownNow();assertTrue(pool.awaitTermination(10,TimeUnit.SECONDS));}}
    private boolean attempt(CountDownLatch ready,CountDownLatch start) throws InterruptedException {auth();try{ready.countDown();start.await();try{service.complete(appointmentId,input());return true;}catch(ManagementException ex){return false;}}finally{SecurityContextHolder.clearContext();}}
}
