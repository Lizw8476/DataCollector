package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jdbi.v3.core.mapper.reflect.ColumnName;

public class Container {
   private String containerName;
   private BigDecimal containerIdentifier;
   private BigDecimal containerUniqueIdentifier;

   @ColumnName("container_name")
   public String getContainerName() {
      return this.containerName;
   }

   public void setContainerName(String containerName) {
      this.containerName = containerName;
   }

   @ColumnName("container_identifier")
   public BigDecimal getContainerIdentifier() {
      return this.containerIdentifier;
   }

   public void setContainerIdentifier(BigDecimal containerIdentifier) {
      this.containerIdentifier = containerIdentifier;
   }

   @ColumnName("container_unique_identifier")
   public BigDecimal getContainerUniqueIdentifier() {
      return this.containerUniqueIdentifier;
   }

   public void setContainerUniqueIdentifier(BigDecimal containerUniqueIdentifier) {
      this.containerUniqueIdentifier = containerUniqueIdentifier;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("containerName", this.containerName).append("containerIdentifier", this.containerIdentifier).append("containerUniqueIdentifier", this.containerUniqueIdentifier).toString();
   }
}
