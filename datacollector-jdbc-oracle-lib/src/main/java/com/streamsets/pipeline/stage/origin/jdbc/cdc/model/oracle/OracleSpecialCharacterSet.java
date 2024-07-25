package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

import java.nio.charset.Charset;
import oracle.i18n.util.LocaleMapper;

public enum OracleSpecialCharacterSet {
   DK8DEC(Charset.forName("ISO-8859-1")),
   N8DEC(Charset.forName("ISO-8859-1")),
   SF8DEC(Charset.forName("ISO-8859-1")),
   S8DEC(Charset.forName("ISO-8859-1")),
   WE8DEC(Charset.forName("ISO-8859-1"));

   public final Charset charset;

   private OracleSpecialCharacterSet(Charset charset) {
      this.charset = charset;
   }

   public Charset getCharset() {
      return this.charset;
   }

   public static Charset specialCharacterSet(String name) {
      Charset charset = null;
      OracleSpecialCharacterSet[] var2 = values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         OracleSpecialCharacterSet value = var2[var4];
         if (value.name().equals(name)) {
            charset = value.charset;
            break;
         }
      }

      return charset;
   }

   public static Charset javaCharacterSet(String name) {
      Charset charset = null;

      try {
         charset = Charset.forName(LocaleMapper.getJavaCharacterSet(1, name));
      } catch (Exception var3) {
         charset = specialCharacterSet(name);
      }

      return charset;
   }

   // $FF: synthetic method
   private static OracleSpecialCharacterSet[] $values() {
      return new OracleSpecialCharacterSet[]{DK8DEC, N8DEC, SF8DEC, S8DEC, WE8DEC};
   }
}
