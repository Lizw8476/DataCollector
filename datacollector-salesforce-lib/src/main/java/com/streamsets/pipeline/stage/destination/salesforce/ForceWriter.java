package com.streamsets.pipeline.stage.destination.salesforce;

import com.sforce.soap.partner.DescribeSObjectResult;
import com.sforce.soap.partner.Field;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectionException;
import com.streamsets.pipeline.api.StageException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class ForceWriter {
   final Map fieldMappings;
   final String sObject;
   final PartnerConnection partnerConnection;

   public ForceWriter(PartnerConnection partnerConnection, String sObject, Map customMappings) throws ConnectionException {
      this.partnerConnection = partnerConnection;
      this.sObject = sObject;
      this.fieldMappings = new HashMap(customMappings);
      DescribeSObjectResult result = partnerConnection.describeSObject(sObject);
      Field[] var5 = result.getFields();
      int var6 = var5.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         Field field = var5[var7];
         String fieldName = field.getName();
         if (!customMappings.containsKey(fieldName)) {
            this.fieldMappings.put(fieldName, "/" + fieldName);
         }
      }

   }

   abstract List writeBatch(String var1, Collection var2, ForceTarget var3) throws StageException;
}
