package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.BinaryLogClient;
import com.streamsets.pipeline.stage.origin.mysql.offset.MySQLBinLogConnectionType;
import com.streamsets.pipeline.stage.origin.mysql.offset.MySQLBinLogOffset;

public class BinaryLogClientExtended extends BinaryLogClient {
   private MySQLBinLogConnectionType connectionType;
   private MySQLBinLogOffset initialOffset;
   private boolean needsMetaData;
   private boolean hasMetaData;

   public BinaryLogClientExtended(String username, String password) {
      super(username, password);
      this.connectionType = MySQLBinLogConnectionType.UNKNOWN;
      this.needsMetaData = false;
      this.hasMetaData = false;
   }

   public BinaryLogClientExtended(String schema, String username, String password) {
      super(schema, username, password);
      this.connectionType = MySQLBinLogConnectionType.UNKNOWN;
      this.needsMetaData = false;
      this.hasMetaData = false;
   }

   public BinaryLogClientExtended(String hostname, int port, String username, String password) {
      super(hostname, port, username, password);
      this.connectionType = MySQLBinLogConnectionType.UNKNOWN;
      this.needsMetaData = false;
      this.hasMetaData = false;
   }

   public BinaryLogClientExtended(String hostname, int port, String schema, String username, String password) {
      super(hostname, port, schema, username, password);
      this.connectionType = MySQLBinLogConnectionType.UNKNOWN;
      this.needsMetaData = false;
      this.hasMetaData = false;
   }

   public MySQLBinLogConnectionType getConnectionType() {
      return this.connectionType;
   }

   public void setConnectionType(MySQLBinLogConnectionType connectionType) {
      this.connectionType = connectionType;
   }

   public MySQLBinLogOffset getInitialOffset() {
      return this.initialOffset;
   }

   public void setInitialOffset(MySQLBinLogOffset initialOffset) {
      if (this.initialOffset == null) {
         this.initialOffset = initialOffset;
         if (initialOffset != null && initialOffset.getMetadataOffset() != null) {
            this.setNeedsMetaData(true);
         } else {
            this.setNeedsMetaData(false);
         }

      }
   }

   public boolean needsMetaData() {
      return this.needsMetaData;
   }

   private void setNeedsMetaData(boolean needsMetaData) {
      this.needsMetaData = needsMetaData;
   }

   public boolean hasMetaData() {
      return this.hasMetaData;
   }

   public void setHasMetaData(boolean hasMetaData) {
      this.hasMetaData = hasMetaData;
   }
}
