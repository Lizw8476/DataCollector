package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerFuzzyRecord {
   private final LogMinerContent content;
   private boolean arrangedForDictionary = false;
   private boolean arrangedForData = false;

   public LogMinerFuzzyRecord(LogMinerContent content) {
      this.content = content;
      this.arrangedForDictionary = false;
      this.arrangedForData = false;
   }

   public void arrangedForDictionary() {
      this.setArrangedForDictionary(true);
   }

   public void arrangedForData() {
      this.setArrangedForData(true);
   }

   public LogMinerContent getContent() {
      return this.content;
   }

   public boolean isArrangedForDictionary() {
      return this.arrangedForDictionary;
   }

   public void setArrangedForDictionary(boolean arrangedForDictionary) {
      this.arrangedForDictionary = arrangedForDictionary;
   }

   public boolean isArrangedForData() {
      return this.arrangedForData;
   }

   public void setArrangedForData(boolean arrangedForData) {
      this.arrangedForData = arrangedForData;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("content", this.content).append("arrangedForDictionary", this.arrangedForDictionary).append("arrangedForData", this.arrangedForData).toString();
   }
}
