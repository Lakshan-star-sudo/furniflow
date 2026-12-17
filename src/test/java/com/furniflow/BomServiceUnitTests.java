package com.furniflow;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.BomService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BomServiceUnitTests {
    @Mock BomItemRepository bom;
    @Mock ProductRepository products;
    @Mock MaterialRepository materials;
    @Mock OrderProductRepository orderProducts;
    @Mock OrderRepository orders;
    BomService service;
    Product manufactured;
    Material wood;
    @BeforeEach void init(){
        service=new BomService(bom,products,materials,orderProducts,orders);
        manufactured=new Product();manufactured.setProductId(3L);manufactured.setProductName("Chair");
        manufactured.setProductType(ProductType.MANUFACTURED);
        wood=new Material();wood.setMaterialId(5L);wood.setMaterialName("Wood");wood.setUnit("m");
        wood.setQuantityInStock(new BigDecimal("9"));
    }
    @Test void requirementsShowsCorrectShortage(){
        BomItem item=new BomItem();item.setMaterial(wood);item.setQuantityPerUnit(new BigDecimal("2.500"));
        when(products.findById(3L)).thenReturn(Optional.of(manufactured));
        when(bom.findByProductProductIdOrderByBomItemIdAsc(3L)).thenReturn(List.of(item));
        var result=service.requirements(3L,4);
        assertTrue(result.bomDefined());assertFalse(result.sufficient());
        assertEquals(0,result.materials().get(0).required().compareTo(new BigDecimal("10.000")));
        assertEquals(0,result.materials().get(0).shortage().compareTo(BigDecimal.ONE));
    }
    @Test void missingBomIsNotReportedAsSufficient(){
        when(products.findById(3L)).thenReturn(Optional.of(manufactured));
        when(bom.findByProductProductIdOrderByBomItemIdAsc(3L)).thenReturn(List.of());
        var result=service.requirements(3L,1);
        assertFalse(result.bomDefined());assertFalse(result.sufficient());
    }
    @Test void rejectsDuplicateMaterialsBeforeWriting(){
        when(products.findById(3L)).thenReturn(Optional.of(manufactured));
        when(materials.findById(5L)).thenReturn(Optional.of(wood));
        var input=new BomService.BomInput(5L,BigDecimal.ONE);
        assertThrows(IllegalArgumentException.class,()->service.replaceBom(3L,List.of(input,input)));
        verify(bom,never()).deleteByProductProductId(anyLong());
    }
    @Test void rejectsZeroOrNegativeQuantities(){
        when(products.findById(3L)).thenReturn(Optional.of(manufactured));
        assertThrows(IllegalArgumentException.class,()->service.replaceBom(3L,List.of(new BomService.BomInput(5L,BigDecimal.ZERO))));
        assertThrows(IllegalArgumentException.class,()->service.requirements(3L,0));
    }
    @Test void rejectsResaleBoms(){
        manufactured.setProductType(ProductType.RESALE);
        when(products.findById(3L)).thenReturn(Optional.of(manufactured));
        assertThrows(IllegalArgumentException.class,()->service.replaceBom(3L,List.of(new BomService.BomInput(5L,BigDecimal.ONE))));
    }
    @Test void orderRequirementsAggregateSameMaterialAcrossProducts(){
        Product second=new Product();second.setProductId(9L);second.setProductType(ProductType.MANUFACTURED);
        OrderProduct first=new OrderProduct();first.setProduct(manufactured);first.setQuantity(2);
        OrderProduct another=new OrderProduct();another.setProduct(second);another.setQuantity(3);
        BomItem one=new BomItem();one.setMaterial(wood);one.setQuantityPerUnit(new BigDecimal("2"));
        BomItem two=new BomItem();two.setMaterial(wood);two.setQuantityPerUnit(new BigDecimal("3"));
        when(orders.existsById(50L)).thenReturn(true);
        when(orderProducts.findByOrderOrderId(50L)).thenReturn(List.of(first,another));
        when(bom.findByProductProductIdOrderByBomItemIdAsc(3L)).thenReturn(List.of(one));
        when(bom.findByProductProductIdOrderByBomItemIdAsc(9L)).thenReturn(List.of(two));
        var result=service.orderRequirements(50L);
        assertEquals(1,result.materials().size());
        assertEquals(0,result.materials().get(0).required().compareTo(new BigDecimal("13")));
        assertEquals(0,result.materials().get(0).shortage().compareTo(new BigDecimal("4")));
    }
    @Test void orderMarksProductsWithoutBom(){
        OrderProduct first=new OrderProduct();first.setProduct(manufactured);first.setQuantity(2);
        when(orders.existsById(50L)).thenReturn(true);
        when(orderProducts.findByOrderOrderId(50L)).thenReturn(List.of(first));
        var result=service.orderRequirements(50L);
        assertFalse(result.allBomsDefined());assertFalse(result.sufficient());
        assertEquals(List.of(3L),result.missingBomProductIds());
    }
}
