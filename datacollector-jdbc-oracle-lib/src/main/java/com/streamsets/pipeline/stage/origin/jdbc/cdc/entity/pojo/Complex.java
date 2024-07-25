package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParserResponse;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerMessageLogMiner;
import java.util.concurrent.CompletableFuture;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class Complex {
   private final MergerEventHandler eventHandler;
   private final MergerMessageLogMiner message;
   private CompletableFuture future;
   private Rosetta rosetta;

   public Complex(MergerEventHandler eventHandler, MergerMessageLogMiner message) {
      this.eventHandler = eventHandler;
      this.message = message;
   }

   public MergerEventHandler getEventHandler() {
      return this.eventHandler;
   }

   public MergerMessageLogMiner getMessage() {
      return this.message;
   }

   public CompletableFuture getFuture() {
      return this.future;
   }

   public void setFuture(CompletableFuture future) {
      this.future = future;
   }

   public Rosetta getRosetta() {
      return this.rosetta;
   }

   public void setRosetta(Rosetta rosetta) {
      this.rosetta = rosetta;
   }

   public void rosetta() {
      this.rosetta = new Rosetta(this.getMessage().getData());
   }

   public void rosetta(SQLParserResponse response) {
      this.rosetta = new Rosetta(this.getMessage().getData(), response);
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("message", this.message).append("rosetta", this.rosetta).toString();
   }
}
