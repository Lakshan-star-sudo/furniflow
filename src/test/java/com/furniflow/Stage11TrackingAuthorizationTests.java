package com.furniflow;
import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.DeliveryTrackingController;
import com.furniflow.service.DeliveryTrackingService;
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
@WebMvcTest(DeliveryTrackingController.class)
@Import(SecurityConfig.class)
class Stage11TrackingAuthorizationTests {
 @Autowired MockMvc mvc;
 @MockitoBean DeliveryTrackingService service;
 @Test @WithMockUser(roles="ADMIN") void adminReads()throws Exception{mvc.perform(get("/api/tracking/active")).andExpect(status().isOk());verify(service).active();}
 @Test @WithMockUser(roles="SALES_STAFF") void salesReadsNotWrites()throws Exception{mvc.perform(get("/api/tracking/active")).andExpect(status().isOk());mvc.perform(post("/api/tracking/1/location")).andExpect(status().isForbidden());verify(service).active();verifyNoMoreInteractions(service);}
 @Test @WithMockUser(roles="DELIVERY_DRIVER",username="driver@example.com") void driverCanSendButNotReadFleet()throws Exception{mvc.perform(post("/api/tracking/1/location").contentType("application/json").content("{\"latitude\":7.2,\"longitude\":79.8,\"accuracy\":10,\"observedMillis\":123}" )).andExpect(status().isNoContent());verify(service).update(1L,"driver@example.com",new DeliveryTrackingService.Fix(7.2,79.8,10.0,123L));mvc.perform(get("/api/tracking/active")).andExpect(status().isForbidden());}
 @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverMayStopOwnSharing()throws Exception{mvc.perform(post("/api/tracking/1/stop")).andExpect(status().isNoContent());verify(service).stop(1L,"user");}
 @Test @WithMockUser(roles="QUALITY_SUPERVISOR") void qualityCannotView()throws Exception{mvc.perform(get("/api/tracking/active")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test void anonymousRejected()throws Exception{mvc.perform(get("/api/tracking/active")).andExpect(status().isUnauthorized());verifyNoInteractions(service);}
}
