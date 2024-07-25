package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.composer.RecordCrafterFactory;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.publisher.EventCasterBasic;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.publisher.EventCasterRich;
import java.util.function.Function;

public enum RecordFormatValues implements Label {
   BASIC("Basic", RecordCrafterFactory::newBasicRecordCrafter, EventCasterBasic::new),
   RICH("Rich", RecordCrafterFactory::newRichRecordCrafter, EventCasterRich::new);

   private final String label;
   private final Function composer;
   private final Function publisher;

   private RecordFormatValues(String label, Function composer, Function publisher) {
      this.label = label;
      this.composer = composer;
      this.publisher = publisher;
   }

   public String getLabel() {
      return this.label;
   }

   public Function getComposer() {
      return this.composer;
   }

   public Function getPublisher() {
      return this.publisher;
   }

   // $FF: synthetic method
   private static RecordFormatValues[] $values() {
      return new RecordFormatValues[]{BASIC, RICH};
   }

   public static final class Name {
      public static final String BASIC = "BASIC";
      public static final String RICH = "RICH";
   }
}
