package com.furniflow;
import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.LocationInventoryController;
import com.furniflow.service.LocationInventoryService;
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
@WebMvcTest(LocationInventoryController.class) @Import(SecurityConfig.class)
class Stage08AuthorizationTests {
 @Autowired MockMvc mvc; @MockitoBean LocationInventoryService service;
 @Test @WithMockUser(roles="SALES_STAFF") void salesMayReserve()throws Exception{mvc.perform(post("/api/location-inventory/reserve/5")).andExpect(status().isOk());verify(service).reserve(5L);}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCannotTransfer()throws Exception{mvc.perform(post("/api/location-inventory/transfer").contentType("application/json").content("{}" )).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="PRODUCTION_MANAGER") void managerMayTransfer()throws Exception{mvc.perform(post("/api/location-inventory/transfer").contentType("application/json").content("{\"productId\":2,\"from\":\"UNALLOCATED\",\"to\":\"SHOWROOM:1\",\"quantity\":2}" )).andExpect(status().isOk());verify(service).transfer(2L,"UNALLOCATED","SHOWROOM:1",2,null);}
 @Test @WithMockUser(roles="QUALITY_SUPERVISOR") void qaCannotReserve()throws Exception{mvc.perform(post("/api/location-inventory/reserve/5")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotViewInventoryAllocations()throws Exception{mvc.perform(get("/api/location-inventory")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="ADMIN") void adminMayCancel()throws Exception{mvc.perform(post("/api/location-inventory/cancel/5")).andExpect(status().isOk());verify(service).cancel(5L);}
 @Test @WithMockUser(roles="PRODUCTION_MANAGER") void managerCannotCancel()throws Exception{mvc.perform(post("/api/location-inventory/cancel/5")).andExpect(status().isForbidden());verifyNoInteractions(service);}
}
