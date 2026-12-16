package com.furniflow;

import com.furniflow.service.DeliverySignature;
import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;

class DeliverySignatureTests {
    static String image(int width,int height,boolean ink) throws Exception {
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();try{g.setColor(Color.WHITE);g.fillRect(0,0,width,height);if(ink){g.setColor(Color.BLACK);g.fillRect(10,10,30,4);}}finally{g.dispose();}
        var out=new ByteArrayOutputStream();ImageIO.write(image,"png",out);return Base64.getEncoder().encodeToString(out.toByteArray());
    }
    @Test void optionalSignatureRemainsOptional(){assertNull(DeliverySignature.normalize(null));assertNull(DeliverySignature.normalize(" "));}
    @Test void validSignatureIsCanonicalPng() throws Exception {String normalized=DeliverySignature.normalize(image(600,220,true));assertTrue(normalized.startsWith("iVBORw0KGgo"));assertTrue(normalized.length()<=48000);assertEquals(normalized,DeliverySignature.normalize(normalized));}
    @Test void rejectBlankSignatureImage() throws Exception {assertThrows(IllegalArgumentException.class,()->DeliverySignature.normalize(image(600,220,false)));}
    @Test void rejectWrongDimensions(){assertThrows(IllegalArgumentException.class,()->DeliverySignature.normalize(image(800,600,true)));}
    @Test void rejectNonPng(){assertThrows(IllegalArgumentException.class,()->DeliverySignature.normalize("aGVsbG8="));}
    @Test void rejectOversizedPayload(){assertThrows(IllegalArgumentException.class,()->DeliverySignature.normalize("A".repeat(48001)));}
}
