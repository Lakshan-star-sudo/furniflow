package com.furniflow.service;
import java.math.BigDecimal;
import java.util.*;
import com.furniflow.entity.QuotationLine;
public final class SalesTerms {
    private SalesTerms(){}
    public static String method(String method){
        if(method==null) return "DELIVERY";
        if(!Set.of("DELIVERY","CUSTOMER_PICKUP").contains(method)) throw new IllegalArgumentException("Choose delivery or customer pickup");
        return method;
    }
    public static BigDecimal fee(String method,BigDecimal fee){
        var f=fee==null?BigDecimal.ZERO:fee;
        if(f.signum()<0||f.scale()>2||f.compareTo(new BigDecimal("9999999999.99"))>0)throw new IllegalArgumentException("Invalid delivery charge");
        if("CUSTOMER_PICKUP".equals(method(method))&&f.signum()!=0)throw new IllegalArgumentException("Customer pickup cannot have a delivery charge");
        return f;
    }
    public static BigDecimal line(Long product,Integer qty,BigDecimal price){
        if(product==null||product<=0||qty==null||qty<1||qty>10000||price==null||price.signum()<0||price.scale()>2||price.compareTo(new BigDecimal("99999999.99"))>0)throw new IllegalArgumentException("Invalid furniture line: choose a product, quantity and valid unit price");
        return price.multiply(BigDecimal.valueOf(qty));
    }
    public static BigDecimal total(BigDecimal subtotal, BigDecimal fee){
        if(subtotal.signum()<=0)throw new IllegalArgumentException("Furniture subtotal must be positive");
        var total=subtotal.add(fee);
        if(total.compareTo(new BigDecimal("9999999999.99"))>0)throw new IllegalArgumentException("Order total exceeds supported limit");
        return total;
    }
    public static BigDecimal quoteTotal(List<QuotationLine> lines,String method,BigDecimal charge){
        if(lines==null||lines.isEmpty()||lines.size()>100)throw new IllegalArgumentException("Add 1–100 furniture lines");
        BigDecimal sum=BigDecimal.ZERO;
        for(var l:lines){if(l==null)throw new IllegalArgumentException("Invalid quotation line");sum=sum.add(line(l.getProductId(),l.getQuantity(),l.getUnitPrice()));}
        return total(sum,fee(method,charge));
    }
}
