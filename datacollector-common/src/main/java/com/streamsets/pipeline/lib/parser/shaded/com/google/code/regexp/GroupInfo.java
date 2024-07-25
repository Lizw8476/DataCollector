package com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp;

public class GroupInfo {
   private int pos;
   private int groupIndex;

   public GroupInfo(int groupIndex, int pos) {
      this.groupIndex = groupIndex;
      this.pos = pos;
   }

   public int pos() {
      return this.pos;
   }

   public int groupIndex() {
      return this.groupIndex;
   }
}
