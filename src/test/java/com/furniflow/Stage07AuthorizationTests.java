package com.furniflow;
import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.SalesFulfillmentController;
import com.furniflow.service.SalesFulfillmentService;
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
@WebMvcTest(SalesFulfillmentController.class)
@Import(SecurityConfig.class)
class Stage07AuthorizationTests {
    @Autowired MockMvc mvc;
    @MockitoBean SalesFulfillmentService service;
    @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotCollect() throws Exception{mvc.perform(post("/api/sales-orders/9/collect").contentType("application/json").content("{\"notes\":\"test\"}")).andExpect(status().isForbidden());verifyNoInteractions(service);}
    @Test @WithMockUser(roles="PRODUCTION_MANAGER") void managerCannotTakeAdvance() throws Exception{mvc.perform(post("/api/sales-orders/9/advance").contentType("application/json").content("{\"amount\":500,\"paymentMethod\":\"CASH\"}")).andExpect(status().isForbidden());verifyNoInteractions(service);}
    @Test @WithMockUser(roles="SALES_STAFF") void salesCanCollect() throws Exception{mvc.perform(post("/api/sales-orders/9/collect").contentType("application/json").content("{\"notes\":\"Collected\"}")).andExpect(status().isOk());verify(service).collect(eq(9L),eq("Collected"),anyString());}
}
