package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.LogMinerEventField;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerParameters {
   private LocalDateTime startDate;
   private LocalDateTime requiredStartDate;
   private LocalDateTime endDate;
   private BigDecimal startChange;
   private BigDecimal requiredStartChange;
   private BigDecimal endChange;
   private BigDecimal options;
   private String info;
   private String status;
   private String container;

   public Map toMap() {
      Map map = new LinkedHashMap();
      map.put(LogMinerEventField.START_DATE.getLabel(), Field.create(Type.DATETIME, this.getStartDate()));
      map.put(LogMinerEventField.REQUIRED_START_DATE.getLabel(), Field.create(Type.DATETIME, this.getRequiredStartDate()));
      map.put(LogMinerEventField.END_DATE.getLabel(), Field.create(Type.DATETIME, this.getEndDate()));
      map.put(LogMinerEventField.START_CHANGE.getLabel(), Field.create(this.getStartChange()));
      map.put(LogMinerEventField.REQUIRED_START_CHANGE.getLabel(), Field.create(this.getRequiredStartChange()));
      map.put(LogMinerEventField.END_CHANGE.getLabel(), Field.create(this.getEndChange()));
      map.put(LogMinerEventField.OPTIONS.getLabel(), Field.create(this.getOptions()));
      map.put(LogMinerEventField.INFO.getLabel(), Field.create(this.getInfo()));
      map.put(LogMinerEventField.STATUS.getLabel(), Field.create(this.getStatus()));
      map.put(LogMinerEventField.CONTAINER.getLabel(), Field.create(this.getContainer()));
      return map;
   }

   public LocalDateTime getStartDate() {
      return this.startDate;
   }

   public void setStartDate(LocalDateTime startDate) {
      this.startDate = startDate;
   }

   public LocalDateTime getRequiredStartDate() {
      return this.requiredStartDate;
   }

   public void setRequiredStartDate(LocalDateTime requiredStartDate) {
      this.requiredStartDate = requiredStartDate;
   }

   public LocalDateTime getEndDate() {
      return this.endDate;
   }

   public void setEndDate(LocalDateTime endDate) {
      this.endDate = endDate;
   }

   public BigDecimal getStartChange() {
      return this.startChange;
   }

   public void setStartChange(BigDecimal startChange) {
      this.startChange = startChange;
   }

   public BigDecimal getRequiredStartChange() {
      return this.requiredStartChange;
   }

   public void setRequiredStartChange(BigDecimal requiredStartChange) {
      this.requiredStartChange = requiredStartChange;
   }

   public BigDecimal getEndChange() {
      return this.endChange;
   }

   public void setEndChange(BigDecimal endChange) {
      this.endChange = endChange;
   }

   public BigDecimal getOptions() {
      return this.options;
   }

   public void setOptions(BigDecimal options) {
      this.options = options;
   }

   public String getInfo() {
      return this.info;
   }

   public void setInfo(String info) {
      this.info = info;
   }

   public String getStatus() {
      return this.status;
   }

   public void setStatus(String status) {
      this.status = status;
   }

   public String getContainer() {
      return this.container;
   }

   public void setContainer(String container) {
      this.container = container;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("startDate", this.startDate).append("requiredStartDate", this.requiredStartDate).append("endDate", this.endDate).append("startChange", this.startChange).append("requiredStartChange", this.requiredStartChange).append("endChange", this.endChange).append("options", this.options).append("info", this.info).append("status", this.status).append("container", this.container).toString();
   }
}
