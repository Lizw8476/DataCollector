package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

public class ControlSequence {
   public final int position;
   public final int length;

   public ControlSequence(int position, int length) {
      this.position = position;
      this.length = length;
   }
}
