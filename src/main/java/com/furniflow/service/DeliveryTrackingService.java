package com.furniflow.service;

import com.furniflow.entity.Delivery;
import com.furniflow.entity.Role;
import com.furniflow.repository.DeliveryRepository;
import com.furniflow.repository.UserRepository;
import com.furniflow.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Comparator;

/** Latest position of an assigned driver's device during an active delivery. */
@Service
public class DeliveryTrackingService {
    private final DeliveryRepository deliveries;
    private final UserRepository users;
    public DeliveryTrackingService(DeliveryRepository deliveries, UserRepository users){this.deliveries=deliveries;this.users=users;}
    public record Fix(Double latitude,Double longitude,Double accuracy,Long observedMillis){}
    public record Position(Long deliveryId, Long orderId, String driverName, String destination,
        Double latitude,Double longitude,Double accuracy,Long observedMillis,Long receivedMillis){}
    private Delivery assigned(Long id,String email){
        var driver=users.findByEmail(email).orElseThrow(()->new AccessDeniedException("Driver account unavailable"));
        if(driver.getRole()!=Role.DELIVERY_DRIVER || !"ACTIVE".equals(driver.getStatus()))throw new AccessDeniedException("Driver account unavailable");
        var d=deliveries.findByIdForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Delivery not found"));
        if(d.getDriver()==null || !driver.getUserId().equals(d.getDriver().getUserId()))throw new AccessDeniedException("Delivery not assigned to you");
        return d;
    }
    @Transactional
    public void update(Long id,String email,Fix fix){
        var d=assigned(id,email);
        if(!"IN_TRANSIT".equals(d.getStatus()))throw new IllegalArgumentException("Location sharing is available only during delivery");
        long now=System.currentTimeMillis();
        validate(fix,now);
        // Ignore duplicate or delayed fixes. Do not refresh their server receipt times.
        if(d.getTrackingObservedMillis()!=null && fix.observedMillis()<=d.getTrackingObservedMillis())return;
        d.recordLocation(fix.latitude(),fix.longitude(),fix.accuracy(),fix.observedMillis(),now);
        deliveries.save(d);
    }
    @Transactional
    public void stop(Long id,String email){
        var d=assigned(id,email);
        d.clearLocation();deliveries.save(d);
    }
    @Transactional(readOnly=true)
    public List<Position> active(){
        return deliveries.findByStatus("IN_TRANSIT").stream().sorted(Comparator.comparing(Delivery::getDeliveryId)).map(d->
            new Position(d.getDeliveryId(),d.getOrder().getOrderId(),d.getDriver()==null?null:d.getDriver().getName(),d.getDeliveryAddress(),
                d.getTrackingLatitude(),d.getTrackingLongitude(),d.getTrackingAccuracy(),d.getTrackingObservedMillis(),d.getTrackingReceivedMillis())).toList();
    }
    static void validate(Fix f,long now){
        if(f==null || f.latitude()==null || f.longitude()==null || f.accuracy()==null || f.observedMillis()==null ||
           !Double.isFinite(f.latitude()) || !Double.isFinite(f.longitude()) || !Double.isFinite(f.accuracy()) ||
           Math.abs(f.latitude())>90 || Math.abs(f.longitude())>180 || f.accuracy()<0 || f.accuracy()>10000 ||
           f.observedMillis()<now-120000L || f.observedMillis()>now+30000L)
            throw new IllegalArgumentException("Invalid or outdated location fix");
    }
}
