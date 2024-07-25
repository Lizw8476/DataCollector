package com.streamsets.pipeline.lib.lineage;

import java.util.function.Function;

public class JSONLineageClient {
   public static void init() {
      JSONLineagePublisher.subscribe(JSONLineageSubscriber::update);
   }

   private JSONLineageClient() {
   }
}
