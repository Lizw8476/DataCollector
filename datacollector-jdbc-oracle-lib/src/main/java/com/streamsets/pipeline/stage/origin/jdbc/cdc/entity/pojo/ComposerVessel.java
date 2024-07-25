package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.ColumnSupport;
import java.util.LinkedHashMap;

public class ComposerVessel {
   private boolean hasNotSupported = false;
   private boolean hasError = false;
   private StageError error = null;
   private final LinkedHashMap rawFields = new LinkedHashMap();
   private final LinkedHashMap hexFields = new LinkedHashMap();
   private final LinkedHashMap endFields = new LinkedHashMap();
   private final LinkedHashMap keyFields = new LinkedHashMap();

   public void putRawField(String column, Field field, DecoderBag bag) {
      this.rawFields.put(column, field);
      this.classify(bag);
   }

   public void putHexField(String column, Field field, DecoderBag bag) {
      this.hexFields.put(column, field);
      this.classify(bag);
   }

   public void putEndField(String column, Field field, DecoderBag bag) {
      this.endFields.put(column, field);
      this.classify(bag);
   }

   public void putKeyField(String column, Field field, DecoderBag bag) {
      this.keyFields.put(column, field);
      this.classify(bag);
   }

   public void classify(DecoderBag bag) {
      if (bag.support == ColumnSupport.UNSUPPORTED) {
         this.setHasNotSupported(true);
      }

      if (bag.error != null) {
         this.setHasError(true);
         this.setError(bag.error);
      }

   }

   public boolean hasNotSupported() {
      return this.hasNotSupported;
   }

   public void setHasNotSupported(boolean hasNotSupported) {
      this.hasNotSupported = hasNotSupported;
   }

   public boolean hasError() {
      return this.hasError;
   }

   public void setHasError(boolean hasError) {
      this.hasError = hasError;
   }

   public StageError getError() {
      return this.error;
   }

   public void setError(StageError error) {
      this.error = error;
   }

   public LinkedHashMap getRawFields() {
      return this.rawFields;
   }

   public LinkedHashMap getHexFields() {
      return this.hexFields;
   }

   public LinkedHashMap getEndFields() {
      return this.endFields;
   }

   public LinkedHashMap getKeyFields() {
      return this.keyFields;
   }
}
