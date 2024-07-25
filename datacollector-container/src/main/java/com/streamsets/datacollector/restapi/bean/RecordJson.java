package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.record.RecordImpl;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class RecordJson {
   private final RecordImpl record;

   public RecordJson(RecordImpl record) {
      this.record = record;
   }

   @JsonCreator
   public RecordJson(@JsonProperty("header") HeaderJson headerJson, @JsonProperty("value") FieldJson value) {
      this.record = new RecordImpl(BeanHelper.unwrapHeader(headerJson), BeanHelper.unwrapField(value));
   }

   public HeaderJson getHeader() {
      return new HeaderJson(this.record.getHeader());
   }

   public Object getValue() {
      return this.record.getValue();
   }

   @JsonIgnore
   public RecordImpl getRecord() {
      return this.record;
   }
}
