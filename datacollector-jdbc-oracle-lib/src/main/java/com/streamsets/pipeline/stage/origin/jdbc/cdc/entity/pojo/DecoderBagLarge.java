package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDataType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleFunction;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import org.apache.commons.codec.binary.Hex;

public class DecoderBagLarge extends DecoderBag {
   private final OracleDataType type;
   private final Charset charset;
   private static final List lobFunctions = new ArrayList();

   DecoderBagLarge(OracleDataType type, Charset charset) {
      this.type = type;
      this.charset = charset;
   }

   public void extract(String stream) {
      super.extract(stream);
      if (this.error == null && this.bin != null) {
         String largeString = new String(this.bin, this.charset);
         Iterator var3 = lobFunctions.iterator();

         while(var3.hasNext()) {
            OracleFunction pattern = (OracleFunction)var3.next();
            DecoderBagLarge bag = new DecoderBagLarge(this.type, this.charset);
            bag.extractLayer(largeString, pattern);
            if (bag.error == null || bag.error != null && !bag.error.getErrorCode().getCode().equals(pattern.formatError.getCode())) {
               this.bin = bag.bin;
               this.hex = bag.hex;
               this.raw = bag.raw;
               this.error = bag.error;
               break;
            }
         }

      }
   }

   public void extractLayer(String stream, OracleFunction pattern) {
      switch (pattern) {
         case HEXTORAW_STRICT:
         case HEXTORAW:
            super.extractHex(stream, pattern);
            break;
         case CAST_TO_RAW:
         case TO_BLOB:
         case TO_CLOB:
            this.extractRaw(stream, pattern);
      }

   }

   public void extractRaw(String stream, OracleFunction pattern) {
      this.raw = stream;
      Optional extract = pattern.extract(stream);
      if (!extract.isPresent() && !stream.equals("''")) {
         this.error = new StageError(pattern.formatError, new Object[]{stream});
      }

      if (this.error == null) {
         if (stream.equals("''")) {
            this.hex = "";
         } else {
            this.raw = (String)extract.get();
            this.bin = this.binFromRaw();
            this.hex = Hex.encodeHexString(this.bin);
         }
      }

   }

   private byte[] binFromRaw() {
      byte[] bin;
      switch (this.type) {
         case BLOB:
            bin = this.raw.getBytes();
            break;
         case CLOB:
         default:
            bin = this.charset.encode(this.raw).array();
      }

      return bin;
   }

   static {
      lobFunctions.add(OracleFunction.TO_BLOB);
      lobFunctions.add(OracleFunction.TO_CLOB);
      lobFunctions.add(OracleFunction.CAST_TO_RAW);
      lobFunctions.add(OracleFunction.HEXTORAW);
   }
}
