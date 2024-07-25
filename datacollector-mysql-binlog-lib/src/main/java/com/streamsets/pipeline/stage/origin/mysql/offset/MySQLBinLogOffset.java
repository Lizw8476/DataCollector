package com.streamsets.pipeline.stage.origin.mysql.offset;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.origin.mysql.Errors;
import java.util.Base64;
import java.util.stream.IntStream;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MySQLBinLogOffset {
   private static final Logger LOG = LoggerFactory.getLogger(MySQLBinLogOffset.class);
   public static final String OFFSET_DELIMITER = "_@@@_";
   private static final String OFFSET_FORMAT_PATTERN = "%s_@@@_%s";
   private SourceOffsetFactory offsetFactory;
   private SourceOffset dataOffset;
   private SourceOffset metadataOffset;

   public MySQLBinLogOffset(SourceOffsetFactory offsetFactory) {
      this.offsetFactory = offsetFactory;
   }

   public MySQLBinLogOffset(MySQLBinLogOffset mySQLBinLogOffset) {
      this.offsetFactory = mySQLBinLogOffset.offsetFactory;
      this.dataOffset = mySQLBinLogOffset.dataOffset;
      this.metadataOffset = mySQLBinLogOffset.metadataOffset;
   }

   public MySQLBinLogOffset loadFromOffsetPair(SourceOffset dataOffset, SourceOffset metadataOffset) {
      this.dataOffset = dataOffset;
      this.metadataOffset = metadataOffset;
      if (dataOffset == null) {
         LOG.info(Utils.format(Errors.MYSQL_021.getMessage(), new Object[0]));
      }

      return this;
   }

   public MySQLBinLogOffset loadFromOffsetString(String offset) {
      String[] offsets = this.deserialize(offset);
      return this.loadFromOffsetPair(offsets.length > 0 && !StringUtils.isEmpty(offsets[0]) ? this.offsetFactory.create(offsets[0]) : null, offsets.length > 1 && !StringUtils.isEmpty(offsets[1]) ? this.offsetFactory.create(offsets[1]) : null);
   }

   public String serialize() {
      return String.format("%s_@@@_%s", encode(this.dataOffset == null ? "" : this.dataOffset.format()), encode(this.metadataOffset == null ? "" : this.metadataOffset.format()));
   }

   private String[] deserialize(String offset) throws StageException {
      if (offset == null) {
         LOG.info(Utils.format(Errors.MYSQL_018.getMessage(), new Object[0]));
         return new String[0];
      } else if (offset.isEmpty()) {
         LOG.info(Utils.format(Errors.MYSQL_019.getMessage(), new Object[0]));
         return new String[0];
      } else {
         String[] offsets = offset.split("_@@@_");
         if (offsets.length > 2) {
            throw new StageException(Errors.MYSQL_020, new Object[]{offset});
         } else {
            if (offsets.length == 1) {
               LOG.warn(Utils.format(Errors.MYSQL_022.getMessage(), new Object[]{offset}));
            }

            IntStream.range(0, offsets.length).forEach((i) -> {
               offsets[i] = decode(offsets[i]);
            });
            return offsets;
         }
      }
   }

   public boolean isEmpty() {
      return this.dataOffset == null && this.metadataOffset == null;
   }

   public static final String encode(String string) {
      try {
         return Base64.getEncoder().encodeToString(string.getBytes());
      } catch (Exception var2) {
         throw new StageException(Errors.MYSQL_028, new Object[]{string});
      }
   }

   public static final String decode(String string) {
      try {
         return new String(Base64.getDecoder().decode(string));
      } catch (Exception var2) {
         throw new StageException(Errors.MYSQL_029, new Object[]{string});
      }
   }

   public SourceOffset getDataOffset() {
      return this.dataOffset;
   }

   public void setDataOffset(SourceOffset dataOffset) {
      this.dataOffset = dataOffset;
   }

   public SourceOffset getMetadataOffset() {
      return this.metadataOffset;
   }

   public void setMetadataOffset(SourceOffset metadataOffset) {
      this.metadataOffset = metadataOffset;
   }

   public String toString() {
      StringBuilder string = new StringBuilder();
      return string.append("MySQLBinLogOffset ").append("{").append("dataOffset: " + (this.dataOffset == null ? "<null>" : this.dataOffset)).append(" - ").append("metadataOffset: " + (this.metadataOffset == null ? "<null>" : this.metadataOffset)).append('}').toString();
   }
}
