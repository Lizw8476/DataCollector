package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.assembler;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.AssemblerException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.DecoderBag;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDataType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleFunction;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class LobBuffer {
   private int maxSize;
   private ByteArrayOutputStream binBuf;
   private ByteArrayOutputStream blobBuf;
   private StringBuffer clobBuf;
   private StringBuffer hexBuf;

   LobBuffer(int maxSize) {
      this.maxSize = maxSize;
      this.binBuf = new ByteArrayOutputStream();
      this.blobBuf = new ByteArrayOutputStream();
      this.clobBuf = new StringBuffer();
      this.hexBuf = new StringBuffer();
   }

   public void write(byte[] b) throws IOException {
      this.blobBuf.write(b);
   }

   public void write(String s) {
      this.clobBuf.append(s);
   }

   public byte[] getBlob() {
      return this.blobBuf.toByteArray();
   }

   public String getClob() {
      return this.clobBuf.toString();
   }

   public void add(DecoderBag bag, TableColumn column) throws IOException {
      switch (OracleDataType.valueOf(column.getType())) {
         case BLOB:
            this.write((byte[])bag.end);
            byte[] blob = this.getBlob();
            if (this.maxSize != -1 && blob.length > this.maxSize) {
               throw new AssemblerException(false, OracleCDCOriginError.ORACLE_CDC_1202, new Object[]{column.getObject(), column.getName(), blob.length, this.maxSize});
            }

            bag.end = blob;
            break;
         case CLOB:
            this.write((String)bag.end);
            String clob = this.getClob();
            if (this.maxSize != -1 && clob.length() > this.maxSize) {
               throw new AssemblerException(false, OracleCDCOriginError.ORACLE_CDC_1202, new Object[]{column.getObject(), column.getName(), clob.length(), this.maxSize});
            }

            bag.end = clob;
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1197, new Object[]{column.getType()});
      }

      this.binBuf.write(bag.bin);
      this.hexBuf.append(bag.hex);
   }

   public DecoderBag toBag(TableColumn column) {
      DecoderBag bag = new DecoderBag();
      String hex = this.hexBuf.toString();
      bag.hex = hex;
      bag.raw = OracleFunction.HEXTORAW_STRICT.insert(hex);
      bag.bin = this.binBuf.toByteArray();
      switch (OracleDataType.valueOf(column.getType())) {
         case BLOB:
            byte[] blob = this.getBlob();
            if (this.maxSize != -1 && blob.length > this.maxSize) {
               throw new AssemblerException(false, OracleCDCOriginError.ORACLE_CDC_1202, new Object[]{column.getObject(), column.getName(), blob.length, this.maxSize});
            }

            bag.end = blob;
            break;
         case CLOB:
            String clob = this.getClob();
            if (this.maxSize != -1 && clob.length() > this.maxSize) {
               throw new AssemblerException(false, OracleCDCOriginError.ORACLE_CDC_1202, new Object[]{column.getObject(), column.getName(), clob.length(), this.maxSize});
            }

            bag.end = clob;
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1197, new Object[]{column.getType()});
      }

      return bag;
   }
}
