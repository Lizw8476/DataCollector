package com.streamsets.pipeline.stage.origin.mysql.offset.position;

import com.github.shyiko.mysql.binlog.BinaryLogClient;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.mysql.Errors;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffset;

public class BinLogPositionSourceOffset implements SourceOffset {
   private static final String OFFSET_DELIMITER = ":";
   private final long position;
   private final String filename;

   public BinLogPositionSourceOffset(String filename, long position) {
      this.filename = filename;
      this.position = position;
   }

   public String format() {
      return String.format("%s:%s", this.filename, this.position);
   }

   public void positionClient(BinaryLogClient client) {
      client.setBinlogFilename(this.filename);
      client.setBinlogPosition(this.position);
   }

   public long getPosition() {
      return this.position;
   }

   public String getFilename() {
      return this.filename;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         BinLogPositionSourceOffset that = (BinLogPositionSourceOffset)o;
         return this.position != that.position ? false : this.filename.equals(that.filename);
      } else {
         return false;
      }
   }

   public int hashCode() {
      int result = (int)(this.position ^ this.position >>> 32);
      result = 31 * result + this.filename.hashCode();
      return result;
   }

   public String toString() {
      return "BinLogPositionSourceOffset{" + this.format() + "}";
   }

   public static BinLogPositionSourceOffset parse(String offset) {
      if (offset == null) {
         throw new StageException(Errors.MYSQL_025, new Object[]{offset});
      } else {
         String[] offsets = offset.split(":");
         if (offsets.length > 2) {
            throw new StageException(Errors.MYSQL_024, new Object[]{offset});
         } else if (offsets.length < 2) {
            throw new StageException(Errors.MYSQL_026, new Object[]{offset});
         } else {
            String filename = offsets[0];
            long position = -1L;

            try {
               position = Long.parseLong(offsets[1]);
            } catch (NumberFormatException var6) {
               throw new StageException(Errors.MYSQL_027, new Object[]{offset});
            }

            return new BinLogPositionSourceOffset(filename, position);
         }
      }
   }
}
