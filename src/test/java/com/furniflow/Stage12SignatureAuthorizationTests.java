package com.furniflow;
import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.DeliveryController;
import com.furniflow.entity.Delivery;
import com.furniflow.repository.OrderProductRepository;
import com.furniflow.service.DeliveryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(DeliveryController.class)
@Import(SecurityConfig.class)
class Stage12SignatureAuthorizationTests {
 @Autowired MockMvc mvc;
 @MockitoBean DeliveryService service;
 @MockitoBean OrderProductRepository lines;
 Delivery signed()throws Exception{Delivery d=new Delivery();d.setStatus("DELIVERED");d.recordProof("Receiver",null,DeliverySignatureTests.image(600,220,true));when(service.getDeliveryById(1L)).thenReturn(d);return d;}
 @Test @WithMockUser(roles="ADMIN") void adminReads()throws Exception{Delivery d=signed();mvc.perform(get("/api/deliveries/1/signature")).andExpect(status().isOk()).andExpect(jsonPath("$.signaturePng").value(d.getProofSignaturePng())).andExpect(header().string("Cache-Control","no-store"));}
 @Test @WithMockUser(roles="SALES_STAFF") void salesReads()throws Exception{signed();mvc.perform(get("/api/deliveries/1/signature")).andExpect(status().isOk());}
 @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotReadArbitrarySignatures()throws Exception{mvc.perform(get("/api/deliveries/1/signature")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="QUALITY_SUPERVISOR") void qualityCannotRead()throws Exception{mvc.perform(get("/api/deliveries/1/signature")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test void anonymousCannotRead()throws Exception{mvc.perform(get("/api/deliveries/1/signature")).andExpect(status().isUnauthorized());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="ADMIN") void unsignedDeliveryHasNoImage()throws Exception{Delivery d=new Delivery();d.setStatus("DELIVERED");when(service.getDeliveryById(1L)).thenReturn(d);mvc.perform(get("/api/deliveries/1/signature")).andExpect(status().isNotFound());}
}
