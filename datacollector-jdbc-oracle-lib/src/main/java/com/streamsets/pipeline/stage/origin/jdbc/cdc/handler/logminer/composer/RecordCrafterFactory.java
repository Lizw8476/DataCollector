package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.composer;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class RecordCrafterFactory {
   public static RecordComposer newBasicRecordCrafter(OracleCDCOriginRealm realm) {
      return (RecordComposer)(realm.getConfiguration().data.trackLobs() ? new RecordCrafterBasicLarge(realm) : new RecordCrafterBasic(realm));
   }

   public static RecordComposer newRichRecordCrafter(OracleCDCOriginRealm realm) {
      return (RecordComposer)(realm.getConfiguration().data.trackLobs() ? new RecordCrafterRichLarge(realm) : new RecordCrafterRich(realm));
   }
}
