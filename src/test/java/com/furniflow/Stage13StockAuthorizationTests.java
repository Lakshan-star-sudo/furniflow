package com.furniflow;

import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.ProductStockMovementController;
import com.furniflow.controller.ProductController;
import com.furniflow.controller.CustomerController;
import com.furniflow.entity.Product;
import com.furniflow.entity.ProductStockMovement;
import com.furniflow.service.ProductService;
import com.furniflow.service.CustomerService;
import com.furniflow.service.ProductDemoSeedService;
import com.furniflow.service.ProductStockMovementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ProductStockMovementController.class,ProductController.class,CustomerController.class})
@Import(SecurityConfig.class)
class Stage13StockAuthorizationTests {
    @Autowired MockMvc mvc;
    @MockitoBean ProductStockMovementService movements;
    @MockitoBean ProductService products;
    @MockitoBean CustomerService customers;
    @MockitoBean ProductDemoSeedService seed;
    private static final String BODY="{\"movementType\":\"ADJUSTMENT\",\"quantity\":4,\"remarks\":\"Verified count\"}";
    @Test @WithMockUser(roles="SALES_STAFF") void salesMayPostMovement()throws Exception{
        Product product=new Product();product.setProductId(1L);
        when(movements.createStockMovement(eq(1L),any())).thenAnswer(inv->{ProductStockMovement m=inv.getArgument(1);m.setProduct(product);return m;});
        mvc.perform(post("/api/product-stock-movements?productId=1").contentType("application/json").content(BODY)).andExpect(status().isCreated());
        verify(movements).createStockMovement(eq(1L),argThat(m->m.getQuantity()==4&&"Verified count".equals(m.getRemarks())));
    }
    @Test @WithMockUser(roles="SALES_STAFF") void reasonRequired()throws Exception{mvc.perform(post("/api/product-stock-movements?productId=1").contentType("application/json").content("{\"movementType\":\"STOCK_IN\",\"quantity\":1}")).andExpect(status().isBadRequest());verifyNoInteractions(movements);}
    @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotPostMovement()throws Exception{mvc.perform(post("/api/product-stock-movements?productId=1").contentType("application/json").content(BODY)).andExpect(status().isForbidden());verifyNoInteractions(movements);}
    @Test @WithMockUser(roles="QUALITY_SUPERVISOR") void qaCannotPostMovement()throws Exception{mvc.perform(post("/api/product-stock-movements?productId=1").contentType("application/json").content(BODY)).andExpect(status().isForbidden());verifyNoInteractions(movements);}
    @Test @WithMockUser(roles="SALES_STAFF") void salesCannotDeleteProduct()throws Exception{mvc.perform(delete("/api/products/1")).andExpect(status().isForbidden());verifyNoInteractions(products);}
@Test
@WithMockUser(roles="SALES_STAFF")
void salesMayDeleteUnusedCustomer() throws Exception {
    mvc.perform(delete("/api/customers/1"))
        .andExpect(status().isNoContent());
    verify(customers).deleteCustomer(1L);
}
    @Test @WithMockUser(roles="ADMIN") void adminMayRequestUnusedProductDeletion()throws Exception{mvc.perform(delete("/api/products/1")).andExpect(status().isNoContent());verify(products).deleteProduct(1L);}
    @Test @WithMockUser(roles="ADMIN") void adminMayRequestUnusedCustomerDeletion()throws Exception{mvc.perform(delete("/api/customers/1")).andExpect(status().isNoContent());verify(customers).deleteCustomer(1L);}
}
