package com.furniflow;
import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.BusinessReportController;
import com.furniflow.service.BusinessReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(BusinessReportController.class)
@Import(SecurityConfig.class)
class Stage10ReportAuthorizationTests {
 @Autowired MockMvc mvc;
 @MockitoBean BusinessReportService service;
 @Test @WithMockUser(roles="ADMIN") void adminCanRead()throws Exception{mvc.perform(get("/api/reports/sales").param("from","2026-12-01").param("to","2026-12-13")).andExpect(status().isOk());verify(service).get("sales","2026-12-01","2026-12-13");}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCannotReadFinanceReports()throws Exception{mvc.perform(get("/api/reports/finance")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCanReadSalesAndDelivery()throws Exception{mvc.perform(get("/api/reports/sales")).andExpect(status().isOk());mvc.perform(get("/api/reports/delivery")).andExpect(status().isOk());verify(service).get("sales",null,null);verify(service).get("delivery",null,null);}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCannotReadRawMaterialsOrPurchasing()throws Exception{mvc.perform(get("/api/reports/inventory")).andExpect(status().isForbidden());mvc.perform(get("/api/reports/purchasing")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="PRODUCTION_MANAGER") void managerCannotReadFinancialReports()throws Exception{mvc.perform(get("/api/reports/finance")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="QUALITY_SUPERVISOR") void qaCannotReadReports()throws Exception{mvc.perform(get("/api/reports/sales")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotReadReports()throws Exception{mvc.perform(get("/api/reports/delivery")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="ADMIN") void adminCannotWriteReports()throws Exception{mvc.perform(post("/api/reports/sales")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test void anonymousCannotRead()throws Exception{mvc.perform(get("/api/reports/sales")).andExpect(status().isUnauthorized());verifyNoInteractions(service);}
}
