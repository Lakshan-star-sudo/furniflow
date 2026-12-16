package com.furniflow.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** Bounded PNG handover evidence. No arbitrary file uploads or HTML. */
public final class DeliverySignature {
    private DeliverySignature() {}
    public static final int MAX_ENCODED_LENGTH = 48000;
    public static String normalize(String input) {
        if (input == null || input.isBlank()) return null;
        if (input.length() > MAX_ENCODED_LENGTH) throw invalid();
        try {
            byte[] bytes = Base64.getDecoder().decode(input);
            // Require a PNG header and the exact signature canvas dimensions.
            if (bytes.length < 33 || bytes[0] != (byte)137 || bytes[1]!=80 || bytes[2]!=78 || bytes[3]!=71 ||
                bytes[4]!=13 || bytes[5]!=10 || bytes[6]!=26 || bytes[7]!=10) throw invalid();
            BufferedImage image;
            try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                var readers = ImageIO.getImageReaders(stream);
                if (!readers.hasNext()) throw invalid();
                ImageReader reader = readers.next();
                try {
                    reader.setInput(stream,true,true);
                    if (!"png".equalsIgnoreCase(reader.getFormatName()) || reader.getWidth(0)!=600 || reader.getHeight(0)!=220) throw invalid();
                    image=reader.read(0);
                } finally { reader.dispose(); }
            }
            // Flatten onto white, strip metadata and reject an effectively empty pad.
            BufferedImage clean=new BufferedImage(600,220,BufferedImage.TYPE_INT_RGB);
            var graphics=clean.createGraphics();
            try { graphics.setColor(java.awt.Color.WHITE); graphics.fillRect(0,0,600,220); graphics.drawImage(image,0,0,null); }
            finally { graphics.dispose(); }
            int ink=0;
            for(int y=0;y<220;y++)for(int x=0;x<600;x++){
                int rgb=clean.getRGB(x,y);
                if(((rgb>>16)&255)<180&&((rgb>>8)&255)<180&&(rgb&255)<180) ink++;
            }
            if(ink<12) throw invalid();
            var out=new ByteArrayOutputStream();
            if(!ImageIO.write(clean,"png",out)) throw invalid();
            String encoded=Base64.getEncoder().encodeToString(out.toByteArray());
            if(encoded.length()>MAX_ENCODED_LENGTH) throw invalid();
            return encoded;
        } catch (IOException | RuntimeException e) { throw invalid(); }
    }
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Signature is invalid or too large. Clear the signature pad and sign again.");}
}
