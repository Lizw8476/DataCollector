package com.streamsets.pipeline.hbase.api.common.producer;

import com.google.common.base.Optional;
import java.util.Arrays;
import java.util.OptionalLong;
import org.apache.hadoop.hbase.util.Bytes;

public class HBaseColumn {
   private Optional cf = Optional.absent();
   private Optional qualifier = Optional.absent();
   private OptionalLong timestamp = OptionalLong.empty();
   public static final long NO_TIMESTAMP = -1L;

   public void setCf(byte[] cf) {
      this.cf = Optional.of(cf);
   }

   public Optional getCf() {
      return this.cf;
   }

   public void setQualifier(byte[] qualifier) {
      this.qualifier = Optional.of(qualifier);
   }

   public Optional getQualifier() {
      return this.qualifier;
   }

   public OptionalLong getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(long timestamp) {
      this.timestamp = OptionalLong.of(timestamp);
   }

   public String getQualifiedName() {
      return Bytes.toString((byte[])this.cf.or(new byte[0])) + ":" + Bytes.toString((byte[])this.qualifier.or(new byte[0]));
   }

   public boolean equals(Object other) {
      boolean result = false;
      if (other instanceof HBaseColumn) {
         HBaseColumn that = (HBaseColumn)other;
         result = Arrays.equals((byte[])that.cf.orNull(), (byte[])this.cf.orNull()) && Arrays.equals((byte[])that.qualifier.orNull(), (byte[])this.qualifier.orNull()) && that.getTimestamp().orElse(-1L) == this.timestamp.orElse(-1L);
      }

      return result;
   }

   public int hashCode() {
      int result = 17;
      result = 31 * result + Arrays.hashCode((byte[])this.cf.orNull());
      result = 31 * result + Arrays.hashCode((byte[])this.qualifier.orNull());
      result = 31 * result + Long.valueOf(this.timestamp.orElse(-1L)).hashCode();
      return result;
   }
}
