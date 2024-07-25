package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.ColumnSupport;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MeinongClass;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleFunction;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.binary.Hex;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class DecoderBag {
   public ColumnSupport support;
   public MeinongClass meinong;
   public StageError error;
   private boolean present;
   public String raw;
   public String hex;
   public byte[] bin;
   public Object end;

   public DecoderBag() {
      this.support = ColumnSupport.SUPPORTED;
      this.meinong = MeinongClass.PRESENT;
      this.error = null;
      this.present = false;
      this.raw = null;
      this.hex = null;
      this.bin = null;
      this.end = null;
   }

   public void extract(String stream) {
      this.extractHex(stream, OracleFunction.HEXTORAW_STRICT);
   }

   protected void extractHex(String stream, OracleFunction pattern) {
      this.raw = stream;
      Optional extract = pattern.extract(stream);
      if (!extract.isPresent() && !stream.equals("''")) {
         this.error = new StageError(pattern.formatError, new Object[]{stream});
      }

      if (this.error == null) {
         if (stream.equals("''")) {
            this.hex = "";
         } else {
            this.hex = (String)extract.get();
         }

         try {
            this.bin = Hex.decodeHex(this.hex.toCharArray());
         } catch (DecoderException var5) {
            this.error = new StageError(OracleCDCOriginError.ORACLE_CDC_1078, new Object[]{stream});
         }
      }

   }

   public boolean isPresent() {
      return this.present;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("support", this.support).append("meinong", this.meinong).append("error", this.error).append("raw", this.raw).append("hex", this.hex).append("bin", this.bin != null ? new String(this.bin, StandardCharsets.UTF_8) : "[]").append("end", this.end).toString();
   }
}
