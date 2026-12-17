package com.furniflow;

import com.furniflow.entity.Customer;
import com.furniflow.entity.Product;
import com.furniflow.repository.CustomerRepository;
import com.furniflow.repository.OrderProductRepository;
import com.furniflow.repository.ProductRepository;
import com.furniflow.repository.ProductStockMovementRepository;
import com.furniflow.service.CustomerServiceImpl;
import com.furniflow.service.ProductServiceImpl;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.util.ReflectionTestUtils.setField;

class Stage13MasterRecordTests {
    private final ProductRepository products=mock(ProductRepository.class);
    private final ProductStockMovementRepository movements=mock(ProductStockMovementRepository.class);
    private final OrderProductRepository lines=mock(OrderProductRepository.class);
    private final CustomerRepository customers=mock(CustomerRepository.class);
    private final EntityManager em=mock(EntityManager.class);
    private final Product product=new Product();
    private final Customer customer=new Customer();
    ProductServiceImpl productService(){
        var service=new ProductServiceImpl(products,movements,lines);
        setField(service,"em",em);
        when(products.findByIdForUpdate(1L)).thenReturn(Optional.of(product));
        return service;
    }
    CustomerServiceImpl customerService(){
        var service=new CustomerServiceImpl(customers);
        setField(service,"em",em);
        when(em.find(Customer.class,1L,LockModeType.PESSIMISTIC_WRITE)).thenReturn(customer);
        return service;
    }
    @SuppressWarnings("unchecked")
    TypedQuery<Long> query(long value){
        TypedQuery<Long> q=mock(TypedQuery.class);
        when(q.setParameter("id",1L)).thenReturn(q);
        when(q.getSingleResult()).thenReturn(value);
        return q;
    }
    void noReferences(){var empty=query(0);when(em.createQuery(anyString(),eq(Long.class))).thenReturn(empty);}
    @Test void productWithPhysicalStockCannotBeDeleted(){product.setStockQuantity(1);var s=productService();assertThrows(IllegalArgumentException.class,()->s.deleteProduct(1L));verify(products,never()).delete(any());}
    @Test void productWithOrderHistoryCannotBeDeleted(){var s=productService();when(lines.existsByProduct_ProductId(1L)).thenReturn(true);assertThrows(IllegalArgumentException.class,()->s.deleteProduct(1L));verify(products,never()).delete(any());}
    @Test void productWithScalarQuotationReferenceCannotBeDeleted(){var s=productService();var used=query(1);when(em.createQuery(contains("join q.lines"),eq(Long.class))).thenReturn(used);assertThrows(IllegalArgumentException.class,()->s.deleteProduct(1L));verify(products,never()).delete(any());}
    @Test void productWithRoutingCannotBeDeleted(){var s=productService();noReferences();var used=query(1);when(em.createQuery(contains("ProductionRouting"),eq(Long.class))).thenReturn(used);assertThrows(IllegalArgumentException.class,()->s.deleteProduct(1L));verify(products,never()).delete(any());}
    @Test void unusedProductCanBeDeleted(){var s=productService();noReferences();s.deleteProduct(1L);verify(products).delete(product);verify(products).flush();verify(em,times(6)).createQuery(anyString(),eq(Long.class));}
    @Test void customerWithOrderCannotBeDeleted(){var s=customerService();var used=query(1);when(em.createQuery(contains("from Order"),eq(Long.class))).thenReturn(used);assertThrows(IllegalArgumentException.class,()->s.deleteCustomer(1L));verify(customers,never()).delete(any());}
    @Test void customerWithQuotationCannotBeDeleted(){var s=customerService();noReferences();var used=query(1);when(em.createQuery(contains("from Quotation"),eq(Long.class))).thenReturn(used);assertThrows(IllegalArgumentException.class,()->s.deleteCustomer(1L));verify(customers,never()).delete(any());}
    @Test void unusedCustomerCanBeDeleted(){var s=customerService();noReferences();s.deleteCustomer(1L);verify(customers).delete(customer);verify(customers).flush();}
    @Test void suppliedProductIdCannotOverwriteExistingRecord(){var s=productService();product.setProductId(1L);assertThrows(IllegalArgumentException.class,()->s.createProduct(product));verify(products,never()).save(any());}
    @Test void suppliedCustomerIdCannotOverwriteExistingRecord(){var s=customerService();customer.setCustomerId(1L);assertThrows(IllegalArgumentException.class,()->s.createCustomer(customer));verify(customers,never()).save(any());}
}
