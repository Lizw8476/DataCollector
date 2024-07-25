package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RuntimeConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDataType;

public class DecoderBagFactory {
   public static DecoderBag create(OracleCDCOriginRealm realm, String type) {
      DecoderBag bag;
      if (realm.getConfiguration().data.trackLobs()) {
         bag = createLarge(realm, type);
      } else {
         bag = new DecoderBag();
      }

      return bag;
   }

   private static DecoderBag createLarge(OracleCDCOriginRealm realm, String type) {
      Object bag;
      if (!OracleDataType.BLOB.name.equals(type) && !OracleDataType.CLOB.name.equals(type)) {
         bag = new DecoderBag();
      } else {
         switch (OracleDataType.valueOf(type)) {
            case BLOB:
               bag = new DecoderBagLarge(OracleDataType.BLOB, RuntimeConstants.BLOB_CHARSET);
               break;
            case CLOB:
               bag = new DecoderBagLarge(OracleDataType.CLOB, realm.getDataHandler().getDatabaseJavaNationalCharacterSet());
               break;
            default:
               bag = new DecoderBag();
         }
      }

      return (DecoderBag)bag;
   }
}
