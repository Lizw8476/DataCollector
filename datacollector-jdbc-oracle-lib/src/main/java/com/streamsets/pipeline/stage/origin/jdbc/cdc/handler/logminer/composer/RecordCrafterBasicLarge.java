package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.composer;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RecordLabelBasic;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.RecordDescriptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Rosetta;

public class RecordCrafterBasicLarge extends RecordCrafterBasic {
   public RecordCrafterBasicLarge(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public RecordDescriptor compose(Rosetta rosetta) {
      RecordDescriptor descriptor = super.compose(rosetta);
      this.setLobHeaders(descriptor, rosetta);
      return descriptor;
   }

   private void setLobHeaders(RecordDescriptor descriptor, Rosetta rosetta) {
      if (rosetta.getLobHeaders().hasLength()) {
         descriptor.getRecord().getHeader().setAttribute(RecordLabelBasic.Header.ORACLE_LOB_LENGTH.path, rosetta.getLobHeaders().getLength());
      }

      if (rosetta.getLobHeaders().hasOffset()) {
         descriptor.getRecord().getHeader().setAttribute(RecordLabelBasic.Header.ORACLE_LOB_OFFSET.path, rosetta.getLobHeaders().getOffset());
      }

      if (rosetta.getLobHeaders().hasOperation()) {
         descriptor.getRecord().getHeader().setAttribute(RecordLabelBasic.Header.ORACLE_LOB_OPERATION.path, rosetta.getLobHeaders().getOperation());
      }

      if (rosetta.getLobHeaders().hasColumn()) {
         descriptor.getRecord().getHeader().setAttribute(RecordLabelBasic.Header.ORACLE_LOB_COLUMN.path, rosetta.getLobHeaders().getColumn());
      }

   }
}
