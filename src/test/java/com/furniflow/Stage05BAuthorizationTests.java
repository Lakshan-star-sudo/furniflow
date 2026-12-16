package com.furniflow;
import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.*;
import com.furniflow.service.*;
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
@WebMvcTest({ProductionControlController.class,OrderLifecycleController.class})
@Import(SecurityConfig.class)
class Stage05BAuthorizationTests {
    @Autowired MockMvc mvc;
    @MockitoBean ProductionControlService control;
    @MockitoBean ProductionRoutingService routing;
    @MockitoBean OrderLifecycleService lifecycle;
    @Test @WithMockUser(roles="QUALITY_SUPERVISOR") void qaCannotCompleteManufacturing() throws Exception {mvc.perform(post("/api/production/control/operations/5").contentType("application/json").content("{\"action\":\"COMPLETE\"}")).andExpect(status().isForbidden());verifyNoInteractions(control);}
    @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotReadProductionTemplates() throws Exception {mvc.perform(get("/api/production/control/routing/2")).andExpect(status().isForbidden());verifyNoInteractions(routing);}
    @Test @WithMockUser(roles="PRODUCTION_MANAGER") void managerCannotReconcileSalesOrder() throws Exception {mvc.perform(post("/api/lifecycle/orders/9/reconcile")).andExpect(status().isForbidden());verifyNoInteractions(lifecycle);}
    @Test @WithMockUser(roles="ADMIN") void adminCanReviewReconciliation() throws Exception {when(lifecycle.preview(9L)).thenReturn(new OrderLifecycleService.Review(9L,"IN_PRODUCTION","COMPLETED","Existing delivery"));mvc.perform(get("/api/lifecycle/orders/9")).andExpect(status().isOk());verify(lifecycle).preview(9L);}
}
