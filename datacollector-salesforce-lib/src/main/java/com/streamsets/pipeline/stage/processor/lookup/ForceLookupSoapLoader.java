package com.streamsets.pipeline.stage.processor.lookup;

import com.google.common.cache.CacheLoader;
import com.sforce.soap.partner.QueryResult;
import com.sforce.soap.partner.fault.ApiFault;
import com.sforce.soap.partner.sobject.SObject;
import com.sforce.ws.ConnectionException;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.salesforce.DataType;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.SoapRecordCreator;
import com.streamsets.pipeline.lib.salesforce.SobjectRecordCreator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ForceLookupSoapLoader extends CacheLoader<String, Optional> {
   private static final Logger LOG = LoggerFactory.getLogger(ForceLookupSoapLoader.class);
   private static final String COUNT = "count";
   private final ForceLookupProcessor processor;

   ForceLookupSoapLoader(ForceLookupProcessor processor) {
      this.processor = processor;
   }

   public Optional load(String key) throws Exception {
      return this.lookupValuesForRecord(key);
   }

   private Optional lookupValuesForRecord(String preparedQuery) throws StageException {
      List lookupItems = new ArrayList();
      SobjectRecordCreator recordCreator = (SobjectRecordCreator)this.processor.getRecordCreator();

      try {
         if (!recordCreator.metadataCacheExists()) {
            recordCreator.buildMetadataCacheFromQuery(this.processor.partnerConnection, preparedQuery);
         }

         QueryResult queryResult = this.processor.getConfig().queryAll ? this.processor.partnerConnection.queryAll(preparedQuery) : this.processor.partnerConnection.query(preparedQuery);
         this.addResult(lookupItems, queryResult);

         while(!queryResult.isDone()) {
            queryResult = this.processor.partnerConnection.queryMore(queryResult.getQueryLocator());
            this.addResult(lookupItems, queryResult);
         }
      } catch (ConnectionException var6) {
         String message = var6 instanceof ApiFault ? ((ApiFault)var6).getExceptionMessage() : var6.getMessage();
         LOG.error(Errors.FORCE_17.getMessage(), new Object[]{preparedQuery, message, var6});
         throw new OnRecordErrorException(Errors.FORCE_17, new Object[]{preparedQuery, message, var6});
      }

      return lookupItems.isEmpty() ? Optional.empty() : Optional.of(lookupItems);
   }

   private void addResult(List lookupItems, QueryResult queryResult) throws StageException {
      SObject[] records = queryResult.getRecords();
      LOG.info("Retrieved {} records", records.length);
      if (this.processor.getRecordCreator().isCountQuery()) {
         DataType dataType = this.processor.columnsToTypes != null ? (DataType)this.processor.columnsToTypes.get("count".toLowerCase()) : DataType.USE_SALESFORCE_TYPE;
         if (dataType == null) {
            dataType = DataType.USE_SALESFORCE_TYPE;
         }

         Field.Type fieldType = dataType == DataType.USE_SALESFORCE_TYPE ? Type.INTEGER : Type.valueOf(dataType.getLabel());
         LinkedHashMap map = new LinkedHashMap();
         map.put("count", Field.create(fieldType, queryResult.getSize()));
         lookupItems.add(map);
      } else {
         for(int i = 0; i < records.length; ++i) {
            lookupItems.add(((SoapRecordCreator)this.processor.getRecordCreator()).addFields(records[i], this.processor.columnsToTypes));
         }
      }

   }
}
