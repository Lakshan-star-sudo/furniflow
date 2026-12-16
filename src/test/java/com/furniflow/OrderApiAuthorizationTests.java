package com.furniflow;

import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.OrderController;
import com.furniflow.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller/security regression tests. No database is required.
 * Prevents accidental disclosure of all customers' orders to delivery drivers.
 */
@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderApiAuthorizationTests {

    @Autowired MockMvc mvc;
    @MockitoBean OrderService orders;

    @Test
    @WithMockUser(roles = "DELIVERY_DRIVER")
    void driverCannotListAllOrders() throws Exception {
        mvc.perform(get("/api/orders")).andExpect(status().isForbidden());
        verify(orders, never()).getAllOrders();
    }

    @Test
    @WithMockUser(roles = "DELIVERY_DRIVER")
    void driverCannotReadOrderByGuessingId() throws Exception {
        mvc.perform(get("/api/orders/123")).andExpect(status().isForbidden());
        verify(orders, never()).getOrderById(anyLong());
    }

    @Test
    @WithMockUser(roles = "DELIVERY_DRIVER")
    void driverCannotModifyOrders() throws Exception {
        mvc.perform(put("/api/orders/123").contentType("application/json")
                .content("{\"status\":\"CONFIRMED\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminStillCanListOrders() throws Exception {
        when(orders.getAllOrders()).thenReturn(List.of());
        mvc.perform(get("/api/orders")).andExpect(status().isOk());
        verify(orders).getAllOrders();
    }

    @Test
    @WithMockUser(roles = "SALES_STAFF")
    void salesStaffStillCanListOrders() throws Exception {
        when(orders.getAllOrders()).thenReturn(List.of());
        mvc.perform(get("/api/orders")).andExpect(status().isOk());
        verify(orders).getAllOrders();
    }

    @Test
    @WithMockUser(roles = "PRODUCTION_MANAGER")
    void productionManagerStillHasReadAccess() throws Exception {
        when(orders.getAllOrders()).thenReturn(List.of());
        mvc.perform(get("/api/orders")).andExpect(status().isOk());
        verify(orders).getAllOrders();
    }

    @Test
    void unauthenticatedCannotListOrders() throws Exception {
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
    }
}
