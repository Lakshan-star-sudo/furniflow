package com.furniflow;
import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.PurchasingController;
import com.furniflow.service.PurchasingService;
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
@WebMvcTest(PurchasingController.class)
@Import(SecurityConfig.class)
class PurchasingAuthorizationTests {
 @Autowired MockMvc mvc;
 @MockitoBean PurchasingService service;
 @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotViewPurchases() throws Exception {mvc.perform(get("/api/purchasing/orders")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCannotCreatePurchases() throws Exception {mvc.perform(post("/api/purchasing/orders").contentType("application/json").content("{}")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="PRODUCTION_MANAGER") void managerCannotApprove() throws Exception {mvc.perform(post("/api/purchasing/orders/1/approve")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="PRODUCTION_MANAGER") void managerCanList() throws Exception {mvc.perform(get("/api/purchasing/orders")).andExpect(status().isOk());verify(service).list();}
 @Test @WithMockUser(roles="ADMIN") void adminCanApprove() throws Exception {mvc.perform(post("/api/purchasing/orders/1/approve")).andExpect(status().isOk());verify(service).approve(eq(1L),anyString());}
}
