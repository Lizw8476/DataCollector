package com.streamsets.datacollector.security.usermgnt;

import com.streamsets.pipeline.api.impl.Utils;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import javax.xml.bind.DatatypeConverter;

public class Hash {
   public static String getMd5Hash(String value) {
      Utils.checkNotNull(value, "value");

      try {
         MessageDigest md = MessageDigest.getInstance("MD5");
         md.update(value.getBytes());
         byte[] digest = md.digest();
         return DatatypeConverter.printHexBinary(digest).toUpperCase();
      } catch (NoSuchAlgorithmException var3) {
         throw new RuntimeException("Should not happen", var3);
      }
   }
}
