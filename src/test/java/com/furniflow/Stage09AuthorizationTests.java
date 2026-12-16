package com.furniflow;
import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.*;
import com.furniflow.service.*;
import com.furniflow.repository.*;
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
@WebMvcTest({OrderTimelineController.class,DeliveryController.class,ActiveDriverController.class})
@Import(SecurityConfig.class)
class Stage09AuthorizationTests {
 @Autowired MockMvc mvc;
 @MockitoBean OrderTimelineService timeline;
 @MockitoBean DeliveryService deliveries;
 @MockitoBean OrderProductRepository lines;
 @MockitoBean UserRepository users;
 @Test @WithMockUser(roles="SALES_STAFF") void salesCanReadTimeline()throws Exception{mvc.perform(get("/api/order-timeline/14")).andExpect(status().isOk());verify(timeline).get(14L);}
 @Test @WithMockUser(roles="ADMIN") void adminCanReadTimeline()throws Exception{mvc.perform(get("/api/order-timeline/14")).andExpect(status().isOk());verify(timeline).get(14L);}
 @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotReadTimeline()throws Exception{mvc.perform(get("/api/order-timeline/14")).andExpect(status().isForbidden());verifyNoInteractions(timeline);}
 @Test @WithMockUser(roles="QUALITY_SUPERVISOR") void qaCannotReadFinancialTimeline()throws Exception{mvc.perform(get("/api/order-timeline/14")).andExpect(status().isForbidden());verifyNoInteractions(timeline);}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCanListDeliveries()throws Exception{when(deliveries.getAllDeliveries()).thenReturn(java.util.List.of());mvc.perform(get("/api/deliveries")).andExpect(status().isOk());verify(deliveries).getAllDeliveries();}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCanListActiveDrivers()throws Exception{when(users.findAll()).thenReturn(java.util.List.of());mvc.perform(get("/api/staff/active-drivers")).andExpect(status().isOk());verify(users).findAll();}
 private com.furniflow.entity.Delivery pendingDelivery(){var d=new com.furniflow.entity.Delivery();d.setDeliveryId(8L);var o=new com.furniflow.entity.Order();o.setOrderId(14L);var c=new com.furniflow.entity.Customer();c.setName("Test customer");o.setCustomer(c);d.setOrder(o);d.setDeliveryDate(java.time.LocalDate.of(2026,12,30));d.setDeliveryAddress("Test address");return d;}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCanSchedule()throws Exception{when(deliveries.createDelivery(eq(14L),any())).thenReturn(pendingDelivery());mvc.perform(post("/api/deliveries?orderId=14").contentType("application/json").content("{\"deliveryDate\":\"2026-12-30\",\"deliveryAddress\":\"Test address\"}")).andExpect(status().isCreated());verify(deliveries).createDelivery(eq(14L),any());}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCanAssignDriver()throws Exception{when(deliveries.assignDriver(8L,5L)).thenReturn(pendingDelivery());mvc.perform(put("/api/deliveries/8/assign-driver/5")).andExpect(status().isOk());verify(deliveries).assignDriver(8L,5L);}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCanEditScheduleOnly()throws Exception{var day=java.time.LocalDate.of(2026,12,30);when(deliveries.updatePendingSchedule(8L,day,"Test address")).thenReturn(pendingDelivery());mvc.perform(put("/api/deliveries/8/schedule").contentType("application/json").content("{\"deliveryDate\":\"2026-12-30\",\"deliveryAddress\":\"Test address\"}")).andExpect(status().isOk());verify(deliveries).updatePendingSchedule(8L,day,"Test address");verify(deliveries,never()).updateDelivery(anyLong(),any());}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCannotDispatchViaGenericUpdate()throws Exception{mvc.perform(put("/api/deliveries/8").contentType("application/json").content("{\"status\":\"IN_TRANSIT\"}")).andExpect(status().isForbidden());verifyNoInteractions(deliveries);}
 @Test @WithMockUser(roles="SALES_STAFF") void salesCannotUseDriverStatus()throws Exception{mvc.perform(put("/api/deliveries/8/my-status?status=DELIVERED")).andExpect(status().isForbidden());verifyNoInteractions(deliveries);}
 @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotReschedule()throws Exception{mvc.perform(put("/api/deliveries/8/schedule").contentType("application/json").content("{}")).andExpect(status().isForbidden());verifyNoInteractions(deliveries);}
 @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotListAllDeliveries()throws Exception{mvc.perform(get("/api/deliveries")).andExpect(status().isForbidden());verifyNoInteractions(deliveries);}
}
