package com.furniflow;
import com.furniflow.entity.*;
import com.furniflow.entity.Order;
import com.furniflow.repository.*;
import com.furniflow.service.DeliveryTrackingService;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class Stage11TrackingTests {
 DeliveryRepository deliveries; UserRepository users; DeliveryTrackingService service; Delivery delivery; User driver; long now;
 @BeforeEach void setup(){deliveries=mock(DeliveryRepository.class);users=mock(UserRepository.class);service=new DeliveryTrackingService(deliveries,users);driver=new User();driver.setUserId(4L);driver.setRole(Role.DELIVERY_DRIVER);driver.setStatus("ACTIVE");driver.setName("Driver");delivery=new Delivery();delivery.setDeliveryId(1L);delivery.setDriver(driver);delivery.setStatus("IN_TRANSIT");Order order=new Order();order.setOrderId(2L);delivery.setOrder(order);when(users.findByEmail("driver")).thenReturn(Optional.of(driver));when(deliveries.findByIdForUpdate(1L)).thenReturn(Optional.of(delivery));now=System.currentTimeMillis();}
 DeliveryTrackingService.Fix fix(long time){return new DeliveryTrackingService.Fix(7.2,79.8,12.0,time);}
 @Test void assignedDriverUpdatesWithoutStockMutation(){service.update(1L,"driver",fix(now));assertEquals(7.2,delivery.getTrackingLatitude());assertEquals(79.8,delivery.getTrackingLongitude());assertEquals(12.0,delivery.getTrackingAccuracy());assertEquals(now,delivery.getTrackingObservedMillis());assertNotNull(delivery.getTrackingReceivedMillis());assertEquals("IN_TRANSIT",delivery.getStatus());assertFalse(delivery.isStockIssued());verify(deliveries).save(delivery);}
 @Test void rejectUnassignedDriver(){User other=new User();other.setUserId(8L);delivery.setDriver(other);assertThrows(AccessDeniedException.class,()->service.update(1L,"driver",fix(now)));verify(deliveries,never()).save(any());}
 @Test void rejectInactiveDriver(){driver.setStatus("INACTIVE");assertThrows(AccessDeniedException.class,()->service.update(1L,"driver",fix(now)));verify(deliveries,never()).save(any());}
 @Test void rejectPendingAndDelivered(){for(String state:List.of("PENDING","DELIVERED")){delivery.setStatus(state);assertThrows(IllegalArgumentException.class,()->service.update(1L,"driver",fix(now)));}verify(deliveries,never()).save(any());}
 @Test void rejectInvalidAndOldCoordinates(){for(var f:List.of(new DeliveryTrackingService.Fix(91.0,79.8,1.0,now),new DeliveryTrackingService.Fix(7.0,181.0,1.0,now),new DeliveryTrackingService.Fix(7.0,79.0,-1.0,now),new DeliveryTrackingService.Fix(Double.NaN,79.0,1.0,now),fix(now-180000),fix(now+90000)))assertThrows(IllegalArgumentException.class,()->service.update(1L,"driver",f));verify(deliveries,never()).save(any());}
 @Test void duplicateOrOutOfOrderFixDoesNotRefresh(){service.update(1L,"driver",fix(now));Long received=delivery.getTrackingReceivedMillis();service.update(1L,"driver",new DeliveryTrackingService.Fix(6.0,80.0,20.0,now-1000));service.update(1L,"driver",fix(now));assertEquals(7.2,delivery.getTrackingLatitude());assertEquals(received,delivery.getTrackingReceivedMillis());verify(deliveries,times(1)).save(delivery);}
 @Test void stopClearsOnlyLocation(){service.update(1L,"driver",fix(now));service.stop(1L,"driver");assertNull(delivery.getTrackingLatitude());assertNull(delivery.getTrackingReceivedMillis());assertEquals("IN_TRANSIT",delivery.getStatus());}
 @Test void deliveredClearsLocation(){service.update(1L,"driver",fix(now));delivery.setStatus("DELIVERED");assertNull(delivery.getTrackingLatitude());assertNull(delivery.getTrackingObservedMillis());}
 @Test void activeViewIncludesRealFixAndNoFix(){when(deliveries.findByStatus("IN_TRANSIT")).thenReturn(List.of(delivery));assertNull(service.active().get(0).latitude());service.update(1L,"driver",fix(now));var row=service.active().get(0);assertEquals(2L,row.orderId());assertEquals(7.2,row.latitude());assertEquals("Driver",row.driverName());}
}
